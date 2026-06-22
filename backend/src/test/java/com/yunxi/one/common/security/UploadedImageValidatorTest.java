package com.yunxi.one.common.security;

import com.yunxi.one.common.api.BusinessException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UploadedImageValidatorTest {

    @Test
    void acceptsImageWhenDeclaredTypeMatchesSignature() {
        byte[] png = {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};

        assertThat(UploadedImageValidator.validate(png, "image/png", 1024)).isEqualTo("image/png");
    }

    @Test
    void rejectsScriptDisguisedAsImage() {
        byte[] script = "<svg onload=alert(1)>".getBytes();

        assertThatThrownBy(() -> UploadedImageValidator.validate(script, "image/png", 1024))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("不匹配");
    }

    @Test
    void rejectsNonWhitelistedImageMimeType() {
        byte[] svg = "<svg xmlns='http://www.w3.org/2000/svg'/>".getBytes();

        assertThatThrownBy(() -> UploadedImageValidator.validate(svg, "image/svg+xml", 1024))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("仅支持");
    }
}
