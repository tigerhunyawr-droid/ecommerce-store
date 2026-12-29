package com.taimoor.store.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("E-Commerce Store API")
                .version("1.0.0")
                .description("Products, server-side carts, checkout with coupons, order "
                        + "lifecycle, stock management and admin statistics for a small "
                        + "online store. All prices are in minor units (paisa/cents) as "
                        + "integers — never floats."));
    }
}
