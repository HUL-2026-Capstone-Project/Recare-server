package com.recare.auth.sms

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SmsProperties::class)
class SolapiSmsConfig {
    @Bean
    fun smsClock(): Clock = Clock.systemDefaultZone()

    @Bean
    fun smsSender(properties: SmsProperties): SmsSender {
        if (!properties.enabled) return DisabledSmsSender()
        properties.validate()
        return SolapiSmsSender(
            SolapiSdkMessageClientFactory.create(properties.apiKey, properties.apiSecret),
            properties.senderNumber
        )
    }
}
