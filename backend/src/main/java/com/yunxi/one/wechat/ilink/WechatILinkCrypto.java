package com.yunxi.one.wechat.ilink;

import com.yunxi.one.common.api.BusinessException;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

final class WechatILinkCrypto {

    private WechatILinkCrypto() {
    }

    static byte[] decryptAes(byte[] encrypted, String encodedKey) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(parseAesKey(encodedKey), "AES"));
        return cipher.doFinal(encrypted);
    }

    static byte[] encryptAes(byte[] plain, byte[] aesKey) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(aesKey, "AES"));
        return cipher.doFinal(plain);
    }

    static byte[] generateAesKey() {
        byte[] key = new byte[16];
        new java.security.SecureRandom().nextBytes(key);
        return key;
    }

    static byte[] parseAesKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("AES key is null or empty");
        }
        if (key.length() == 32 && key.matches("[0-9a-fA-F]+")) {
            return HexFormat.of().parseHex(key);
        }

        byte[] decoded = Base64.getDecoder().decode(key);
        if (decoded.length == 16) {
            return decoded;
        }
        if (decoded.length == 32) {
            String hex = new String(decoded, StandardCharsets.US_ASCII);
            if (hex.matches("[0-9a-fA-F]+")) {
                return HexFormat.of().parseHex(hex);
            }
        }
        throw new IllegalArgumentException("Invalid AES key length: " + decoded.length + " bytes");
    }

    static String md5Hex(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("MD5").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new BusinessException(50020, "计算文件MD5失败");
        }
    }

    static String md5HexBytes(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(data));
        } catch (Exception exception) {
            throw new BusinessException(50020, "计算文件MD5失败");
        }
    }

    static String sha256Hex(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
