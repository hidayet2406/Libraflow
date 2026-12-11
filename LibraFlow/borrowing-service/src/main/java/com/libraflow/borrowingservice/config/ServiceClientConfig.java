package com.libraflow.borrowingservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class ServiceClientConfig {
    @Bean("userServiceRestClient")
    RestClient userServiceRestClient(RestClient.Builder builder, ClientHttpRequestFactory serviceRequestFactory,
                                    @Value("${app.services.user-url}") String baseUrl) {
        return builder.clone().baseUrl(baseUrl).requestFactory(serviceRequestFactory).build();
    }

    @Bean("bookServiceRestClient")
    RestClient bookServiceRestClient(RestClient.Builder builder, ClientHttpRequestFactory serviceRequestFactory,
                                    @Value("${app.services.book-url}") String baseUrl) {
        return builder.clone().baseUrl(baseUrl).requestFactory(serviceRequestFactory).build();
    }

    @Bean
    ClientHttpRequestFactory serviceRequestFactory(
            @Value("${app.services.connect-timeout-ms:1000}") int connectTimeoutMs,
            @Value("${app.services.read-timeout-ms:3000}") int readTimeoutMs) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        return factory;
    }
}
