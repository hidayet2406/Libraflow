package com.libraflow.borrowingservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
        var recoverer = new DeadLetterPublishingRecoverer(template,
                (record, exception) -> new TopicPartition(record.topic() + ".DLT", record.partition()));
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
    }

    @Bean
    ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory, DefaultErrorHandler kafkaErrorHandler) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, String>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean NewTopic borrowingCommandsTopic(@Value("${app.kafka.topics.borrowing-commands}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }
    @Bean NewTopic borrowingCommandsDlt(@Value("${app.kafka.topics.borrowing-commands}") String name) {
        return TopicBuilder.name(name + ".DLT").partitions(3).replicas(1).build();
    }
    @Bean NewTopic bookEventsTopic(@Value("${app.kafka.topics.book-events}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }
    @Bean NewTopic bookEventsDlt(@Value("${app.kafka.topics.book-events}") String name) {
        return TopicBuilder.name(name + ".DLT").partitions(3).replicas(1).build();
    }
    @Bean NewTopic borrowingEventsTopic(@Value("${app.kafka.topics.borrowing-events}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }
}
