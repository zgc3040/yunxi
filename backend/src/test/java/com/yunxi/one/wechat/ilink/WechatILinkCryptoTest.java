package com.yunxi.one.wechat.ilink;

import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WechatILinkCryptoTest {

    private static final byte[] KEY = "0123456789abcdef".getBytes(StandardCharsets.US_ASCII);

    @Test
    void parsesHexAndBase64Keys() {
        assertThat(WechatILinkCrypto.parseAesKey("30313233343536373839616263646566")).isEqualTo(KEY);
        assertThat(WechatILinkCrypto.parseAesKey(Base64.getEncoder().encodeToString(KEY))).isEqualTo(KEY);
    }

    @Test
    void decryptsMediaPayload() throws Exception {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY, "AES"));
        byte[] encrypted = cipher.doFinal("wechat-media".getBytes(StandardCharsets.UTF_8));

        assertThat(WechatILinkCrypto.decryptAes(encrypted, Base64.getEncoder().encodeToString(KEY)))
                .isEqualTo("wechat-media".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void rejectsInvalidKeys() {
        assertThatThrownBy(() -> WechatILinkCrypto.parseAesKey("bad"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void producesStableDigests() {
        assertThat(WechatILinkCrypto.md5Hex("abc")).isEqualTo("900150983cd24fb0d6963f7d28e17f72");
        assertThat(WechatILinkCrypto.sha256Hex("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}
