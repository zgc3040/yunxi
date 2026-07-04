package com.yunxi.ai.module.auth.dto;

public class PasswordPublicKeyResponse {

    private String algorithm;
    private String publicKey;

    public PasswordPublicKeyResponse(String algorithm, String publicKey) {
        this.algorithm = algorithm;
        this.publicKey = publicKey;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public void setAlgorithm(String algorithm) {
        this.algorithm = algorithm;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public void setPublicKey(String publicKey) {
        this.publicKey = publicKey;
    }
}
