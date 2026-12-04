package com.soundwave.backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI soundwaveOpenApi() {
        return new OpenAPI().info(new Info()
                .title("SoundWave API")
                .description("REST API музыкального сервиса SoundWave")
                .version("v1"));
    }
}
