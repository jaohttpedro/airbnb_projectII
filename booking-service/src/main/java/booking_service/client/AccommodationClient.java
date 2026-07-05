package booking_service.client;

import booking_service.client.dto.AccommodationResponse;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Optional;

@Component
public class AccommodationClient {

    private final RestClient restClient;

    public AccommodationClient(@LoadBalanced RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder
                .baseUrl("http://accommodation-service")
                .build();
    }

    public Optional<AccommodationResponse> findAccommodationById(Long propertyId) {
        try {
            AccommodationResponse accommodation = restClient.get()
                    .uri("/accommodations/{id}", propertyId)
                    .retrieve()
                    .body(AccommodationResponse.class);

            return Optional.ofNullable(accommodation);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().is4xxClientError()) {
                return Optional.empty();
            }
            throw ex;
        } catch (Exception ex) {
            System.err.println("Falha ao consultar accommodation-service. propertyId=" + propertyId + ", erro=" + ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
