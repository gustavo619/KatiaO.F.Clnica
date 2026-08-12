package com.clinicaestoque.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentacao interativa da API, disponivel em /swagger-ui.html apos subir
 * a aplicacao (ex.: http://localhost:8080/swagger-ui.html).
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI clinicaEstoqueOpenApi() {
        final String esquemaBearer = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("Clinica Estoque API")
                        .description("API de controle de estoque e prontuario para clinicas de estetica e enfermagem.")
                        .version("v1"))
                .addSecurityItem(new SecurityRequirement().addList(esquemaBearer))
                .components(new Components().addSecuritySchemes(esquemaBearer,
                        new SecurityScheme()
                                .name(esquemaBearer)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
