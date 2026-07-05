package api_gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.web.servlet.function.RequestPredicates.path;

/**
 * Rotas do gateway, uma por serviço: cada uma diz "requisições que batem nesse
 * path vão pra esse serviço, resolvido via Eureka (lb = load balanced)".
 *
 * Isso está em código Java (RouterFunction), não em application.properties,
 * porque essa é a variante nova do Spring Cloud Gateway
 * (spring-cloud-starter-gateway-server-webmvc, baseada em Servlet/WebMvc em vez
 * de reativa) — o formato de rotas por properties (spring.cloud.gateway.routes[n])
 * é da variante reativa antiga e simplesmente não é lido aqui.
 */
@Configuration
public class GatewayRoutesConfig {

    @Bean
    public RouterFunction<ServerResponse> userServiceRoute() {
        return route("user-service")
                .route(path("/users/**"), http())
                .filter(lb("user-service"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> accommodationServiceRoute() {
        return route("accommodation-service")
                .route(path("/accommodations/**"), http())
                .filter(lb("accommodation-service"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> bookingServiceRoute() {
        return route("booking-service")
                .route(path("/bookings/**"), http())
                .filter(lb("booking-service"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> paymentServiceRoute() {
        return route("payment-service")
                .route(path("/payments/**"), http())
                .filter(lb("payment-service"))
                .build();
    }
}
