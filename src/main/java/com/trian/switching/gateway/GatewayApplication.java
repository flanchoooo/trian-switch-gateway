package com.trian.switching.gateway;

import com.trian.switching.gateway.config.Q2ConfigLoader;
import com.trian.switching.gateway.config.SpringContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class GatewayApplication {
    private static final Logger log = LoggerFactory.getLogger(GatewayApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    @Bean
    public CommandLineRunner startQ2(Q2ConfigLoader q2) {
        return args -> {
            log.info("Starting jPOS Q2 and ISO servers");
            q2.start();
        };
    }
}

