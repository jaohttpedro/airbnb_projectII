package booking_service.client;

import booking_service.client.dto.UserResponse;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Optional;

@Component
public class UserClient {

    private final RestClient restClient;

    public UserClient(@LoadBalanced RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder
                .baseUrl("http://user-service")
                .build();
    }

    public Optional<UserResponse> findUserById(Long userId) {
        try {
            UserResponse user = restClient.get()
                    .uri("/users/{id}", userId)
                    .retrieve()
                    .body(UserResponse.class);

            return Optional.ofNullable(user);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().is4xxClientError()) {
                return Optional.empty();
            }
            throw ex;
        } catch (Exception ex) {
            System.err.println("Falha ao consultar user-service. userId=" + userId + ", erro=" + ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
