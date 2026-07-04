package com.yunxi.ai.module.generation.provider;

public interface TextChunkHandler {
    void onChunk(String chunk) throws Exception;
}
