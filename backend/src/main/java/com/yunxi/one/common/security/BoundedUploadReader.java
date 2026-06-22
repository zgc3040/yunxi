package com.yunxi.one.common.security;

import com.yunxi.one.common.api.BusinessException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class BoundedUploadReader {
    private static final int BUFFER_SIZE = 8192;

    private BoundedUploadReader() {
    }

    public static byte[] read(InputStream input, int maxBytes, int errorCode, String errorMessage) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream(Math.min(maxBytes, BUFFER_SIZE));
        byte[] buffer = new byte[BUFFER_SIZE];
        int total = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            if (total > maxBytes - read) {
                throw new BusinessException(errorCode, errorMessage);
            }
            output.write(buffer, 0, read);
            total += read;
        }
        return output.toByteArray();
    }
}
