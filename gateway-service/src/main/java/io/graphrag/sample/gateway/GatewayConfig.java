package io.graphrag.sample.gateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Gateway route declarations, active only under the "indexer" Spring profile.
 * At normal runtime the route comes from application.yml
 * (spring.cloud.gateway.server.webflux.routes) and the ORDERS_URI env var.
 */
@Profile("indexer")
@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("orders", r -> r.path("/api/v1/orders/**").uri("http://orders-service"))
                .build();
    }
}
