package com.yunxi.one.chat.dto;

public class MemoryHit {

    private final Long id;
    private final String content;
    private final double score;

    public MemoryHit(Long id, String content, double score) {
        this.id = id;
        this.content = content;
        this.score = score;
    }

    public Long getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public double getScore() {
        return score;
    }
}
