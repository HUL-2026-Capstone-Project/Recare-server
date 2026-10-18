package com.recare.auth.sms

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import java.net.http.HttpClient
import java.time.Clock
import java.time.Duration

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SmsProperties::class)
class SensHttpConfig {
    @Bean
    fun smsClock(): Clock = Clock.systemDefaultZone()

    @Bean
    fun smsSender(properties: SmsProperties, @Qualifier("smsClock") clock: Clock): SmsSender {
        if (!properties.enabled) return DisabledSmsSender()
        return when (properties.provider) {
            SmsProperties.Provider.SENS -> {
                properties.sens.validate()
                SensSmsSender(RestClient.builder().requestFactory(requestFactory(properties.sens)).build(), properties.sens, clock)
            }
            SmsProperties.Provider.SOLAPI -> {
                properties.solapi.validate()
                val factory = requestFactory(properties.solapi.connectTimeout, properties.solapi.readTimeout)
                SolapiSmsSender(RestClient.builder().requestFactory(factory).build(), properties.solapi, clock)
            }
        }
    }

    internal fun requestFactory(properties: SmsProperties.Sens): JdkClientHttpRequestFactory =
        requestFactory(properties.connectTimeout, properties.readTimeout)

    internal fun requestFactory(connectTimeout: Duration, readTimeout: Duration): JdkClientHttpRequestFactory {
        val client = HttpClient.newBuilder()
            .connectTimeout(connectTimeout)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build()
        return JdkClientHttpRequestFactory(client).apply { setReadTimeout(readTimeout) }
    }
}
