package booking_service.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    /**
     * Builder "normal", sem balanceamento de carga. Fica marcado como @Primary
     * para que qualquer injeção sem qualificador (incluindo o próprio cliente
     * interno do Eureka) use este e não o balanceado abaixo.
     */
    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    /**
     * Builder balanceado, resolve nomes de serviço (ex: "user-service") via Eureka.
     * Só é injetado onde o parâmetro é explicitamente anotado com @LoadBalanced.
     */
    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}
