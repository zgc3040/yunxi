package com.yunxi.one.chat;

import com.yunxi.one.model.dto.ChatModelResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ConversationBillingPolicyTest {

    @Test
    void doesNotChargeMissingModelResponse() {
        assertThat(ConversationBillingPolicy.shouldCharge(null)).isFalse();
    }

    @Test
    void doesNotChargeBlankModelResponse() {
        ChatModelResponse response = new ChatModelResponse();

        assertThat(ConversationBillingPolicy.shouldCharge(response)).isFalse();
    }
}
