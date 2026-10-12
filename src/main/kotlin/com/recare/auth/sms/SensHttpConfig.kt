package com.recare.auth.sms

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import java.net.http.HttpClient
import java.time.Clock

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SmsProperties::class)
class SensHttpConfig {
    @Bean
    fun smsClock(): Clock = Clock.systemDefaultZone()

    @Bean
    fun smsSender(properties: SmsProperties, @Qualifier("smsClock") clock: Clock): SmsSender {
        if (!properties.enabled) return DisabledSmsSender()
        properties.sens.validate()
        return SensSmsSender(RestClient.builder().requestFactory(requestFactory(properties.sens)).build(), properties.sens, clock)
    }

    internal fun requestFactory(properties: SmsProperties.Sens): JdkClientHttpRequestFactory {
        val client = HttpClient.newBuilder()
            .connectTimeout(properties.connectTimeout)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build()
        return JdkClientHttpRequestFactory(client).apply { setReadTimeout(properties.readTimeout) }
    }
}
