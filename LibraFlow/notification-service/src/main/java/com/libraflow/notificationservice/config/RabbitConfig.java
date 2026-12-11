package com.libraflow.notificationservice.config;

import org.springframework.amqp.core.*;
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
    @Bean TopicExchange notificationExchange(@Value("${app.rabbitmq.exchange}") String name) {
        return ExchangeBuilder.topicExchange(name).durable(true).build();
    }
    @Bean DirectExchange notificationDeadLetterExchange(@Value("${app.rabbitmq.dead-letter-exchange}") String name) {
        return ExchangeBuilder.directExchange(name).durable(true).build();
    }
    @Bean Queue notificationQueue(@Value("${app.rabbitmq.queue}") String name,
                                  @Value("${app.rabbitmq.dead-letter-exchange}") String dlx,
                                  @Value("${app.rabbitmq.dead-letter-routing-key}") String key) {
        return QueueBuilder.durable(name).deadLetterExchange(dlx).deadLetterRoutingKey(key).build();
    }
    @Bean Queue notificationDeadLetterQueue(@Value("${app.rabbitmq.dead-letter-queue}") String name) {
        return QueueBuilder.durable(name).build();
    }
    @Bean Binding borrowedBinding(@Qualifier("notificationQueue") Queue notificationQueue, TopicExchange notificationExchange,
                                  @Value("${app.rabbitmq.routing-keys.borrowed}") String key) {
        return BindingBuilder.bind(notificationQueue).to(notificationExchange).with(key);
    }
    @Bean Binding returnedBinding(@Qualifier("notificationQueue") Queue notificationQueue, TopicExchange notificationExchange,
                                  @Value("${app.rabbitmq.routing-keys.returned}") String key) {
        return BindingBuilder.bind(notificationQueue).to(notificationExchange).with(key);
    }
    @Bean Binding deadLetterBinding(@Qualifier("notificationDeadLetterQueue") Queue notificationDeadLetterQueue, DirectExchange notificationDeadLetterExchange,
                                    @Value("${app.rabbitmq.dead-letter-routing-key}") String key) {
        return BindingBuilder.bind(notificationDeadLetterQueue).to(notificationDeadLetterExchange).with(key);
    }
    @Bean RetryOperationsInterceptor rabbitRetryInterceptor(
            @Value("${app.notification.retry.max-attempts:3}") int attempts,
            @Value("${app.notification.retry.initial-interval-ms:1000}") long initial,
            @Value("${app.notification.retry.multiplier:2}") double multiplier,
            @Value("${app.notification.retry.max-interval-ms:10000}") long max) {
        return RetryInterceptorBuilder.stateless().maxAttempts(attempts)
                .backOffOptions(initial, multiplier, max).recoverer(new RejectAndDontRequeueRecoverer()).build();
    }
    @Bean SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory,
                                                                                 RetryOperationsInterceptor rabbitRetryInterceptor) {
        var factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setAdviceChain(rabbitRetryInterceptor);
        return factory;
    }
}
