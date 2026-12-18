package com.libraflow.notificationservice.config;

import org.springframework.amqp.core.DirectExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    @Bean
    DirectExchange emailExchange(@Value("${app.email.exchange}") String name) {
        return new DirectExchange(name, true, false);
    }
}
