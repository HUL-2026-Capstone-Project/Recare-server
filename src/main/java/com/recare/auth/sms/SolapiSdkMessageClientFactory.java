package com.recare.auth.sms;

/** Java entry point for the official SDK, compatible with this project's Kotlin 2.1 compiler. */
public final class SolapiSdkMessageClientFactory {
    private SolapiSdkMessageClientFactory() {}

    public static SolapiMessageClient create(String apiKey, String apiSecret) {
        return new SolapiSdkMessageClient(apiKey, apiSecret);
    }
}
