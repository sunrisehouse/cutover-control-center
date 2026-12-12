package com.cutover;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CutoverApplication {
    public static void main(String[] args) {
        SpringApplication.run(CutoverApplication.class, args);
    }
}
