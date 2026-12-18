package com.libraflow.borrowingservice.client;

import com.libraflow.borrowingservice.exception.ServiceUnavailableException;
import com.libraflow.borrowingservice.exception.UserNotFoundException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class UserServiceClient {
    private final RestClient client;

    public UserServiceClient(@Qualifier("userServiceRestClient") RestClient client) { this.client = client; }

    @CircuitBreaker(name = "userService", fallbackMethod = "userServiceFallback")
    @Retry(name = "userService")
    public void verifyActiveUser(String email, String bearerToken) {
        try {
            UserProfile profile = client.get().uri("/api/users/me")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError,
                            (request, response) -> { throw new UserNotFoundException(email); })
                    .body(UserProfile.class);
            if (profile == null || profile.email() == null || !email.equalsIgnoreCase(profile.email())) {
                throw new UserNotFoundException(email);
            }
        } catch (UserNotFoundException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("User", exception);
        }
    }

    public void userServiceFallback(String email, String bearerToken, Throwable cause) {
        if (cause instanceof UserNotFoundException exception) throw exception;
        throw new ServiceUnavailableException("User", cause);
    }

    private record UserProfile(String email) { }
}
