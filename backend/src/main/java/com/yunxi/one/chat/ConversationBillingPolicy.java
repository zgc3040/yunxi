package com.yunxi.one.chat;

import com.yunxi.one.model.dto.ChatModelResponse;

final class ConversationBillingPolicy {

    private ConversationBillingPolicy() {
    }

    static boolean shouldCharge(ChatModelResponse response) {
        return response != null && response.firstContent() != null && !response.firstContent().isBlank();
    }
}
