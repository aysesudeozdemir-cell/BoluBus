package com.bolubus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BoluBusApplication {
    public static void main(String[] args) {
        SpringApplication.run(BoluBusApplication.class, args);
    }
}