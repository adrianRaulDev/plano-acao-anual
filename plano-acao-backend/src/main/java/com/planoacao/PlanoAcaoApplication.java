package com.planoacao;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PlanoAcaoApplication {
    public static void main(String[] args) {
        SpringApplication.run(PlanoAcaoApplication.class, args);
    }
}
