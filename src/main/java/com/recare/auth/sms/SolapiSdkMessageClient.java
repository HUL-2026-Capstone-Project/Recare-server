package com.recare.auth.sms;

import com.solapi.sdk.SolapiClient;
import com.solapi.sdk.message.model.Message;
import com.solapi.sdk.message.service.DefaultMessageService;

/** Calls the official Java-compatible SDK without exposing its Kotlin metadata to the app's Kotlin compiler. */
final class SolapiSdkMessageClient implements SolapiMessageClient {
    private final DefaultMessageService service;

    SolapiSdkMessageClient(String apiKey, String apiSecret) {
        this.service = SolapiClient.INSTANCE.createInstance(apiKey, apiSecret);
    }

    @Override
    public String send(String from, String to, String text) {
        Message message = new Message();
        message.setFrom(from);
        message.setTo(to);
        message.setText(text);

        try {
            var response = service.send(message, null);
            if (response == null || response.getGroupInfo() == null) {
                return null;
            }
            return response.getGroupInfo().getGroupId();
        } catch (Exception ignored) {
            // The provider exception may contain request details or credentials; do not retain it.
            throw new IllegalStateException("SOLAPI request failed");
        }
    }
}
