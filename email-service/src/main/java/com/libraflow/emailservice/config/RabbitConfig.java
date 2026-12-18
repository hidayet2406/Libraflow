package com.libraflow.emailservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.interceptor.RetryOperationsInterceptor;

@Configuration
public class RabbitConfig {
    @Bean
    DirectExchange emailExchange(@Value("${app.rabbitmq.exchange}") String name) {
        return new DirectExchange(name, true, false);
    }

    @Bean
    DirectExchange emailDeadLetterExchange(@Value("${app.rabbitmq.dead-letter-exchange}") String name) {
        return new DirectExchange(name, true, false);
    }

    @Bean
    Queue emailQueue(@Value("${app.rabbitmq.queue}") String name,
                     @Value("${app.rabbitmq.dead-letter-exchange}") String dlx,
                     @Value("${app.rabbitmq.dead-letter-routing-key}") String key) {
        return QueueBuilder.durable(name).deadLetterExchange(dlx).deadLetterRoutingKey(key).build();
    }

    @Bean
    Queue emailDeadLetterQueue(@Value("${app.rabbitmq.dead-letter-queue}") String name) {
        return QueueBuilder.durable(name).build();
    }

    @Bean
    Binding emailBinding(@Qualifier("emailQueue") Queue emailQueue,
                         @Qualifier("emailExchange") DirectExchange emailExchange,
                         @Value("${app.rabbitmq.routing-key}") String key) {
        return BindingBuilder.bind(emailQueue).to(emailExchange).with(key);
    }

    @Bean
    Binding emailDeadLetterBinding(@Qualifier("emailDeadLetterQueue") Queue emailDeadLetterQueue,
                                   @Qualifier("emailDeadLetterExchange") DirectExchange emailDeadLetterExchange,
                                   @Value("${app.rabbitmq.dead-letter-routing-key}") String key) {
        return BindingBuilder.bind(emailDeadLetterQueue).to(emailDeadLetterExchange).with(key);
    }

    @Bean
    RetryOperationsInterceptor emailRetryInterceptor(
            @Value("${app.retry.max-attempts:3}") int attempts,
            @Value("${app.retry.initial-interval-ms:1000}") long initial,
            @Value("${app.retry.multiplier:2}") double multiplier,
            @Value("${app.retry.max-interval-ms:10000}") long max) {
        return RetryInterceptorBuilder.stateless().maxAttempts(attempts)
                .backOffOptions(initial, multiplier, max)
                .recoverer(new RejectAndDontRequeueRecoverer())
                .build();
    }

    @Bean
    SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory, RetryOperationsInterceptor emailRetryInterceptor) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setAdviceChain(emailRetryInterceptor);
        return factory;
    }
}
