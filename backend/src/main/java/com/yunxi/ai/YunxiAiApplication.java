package com.yunxi.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class YunxiAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(YunxiAiApplication.class, args);
    }
}
