package com.yunxi.one.common.security;

import com.yunxi.one.common.api.BusinessException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoundedUploadReaderTest {

    @Test
    void readsUploadWithinLimit() throws Exception {
        byte[] bytes = {1, 2, 3, 4};

        assertThat(BoundedUploadReader.read(new ByteArrayInputStream(bytes), 4, 40499, "too large"))
                .containsExactly(bytes);
    }

    @Test
    void rejectsUploadBeforeBufferingPastLimit() {
        byte[] bytes = new byte[8193];

        assertThatThrownBy(() -> BoundedUploadReader.read(
                new ByteArrayInputStream(bytes), 8192, 40499, "too large"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("too large");
    }
}
