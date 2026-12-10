package com.college.campcon.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI campconOpenAPI() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("CampCon API")
                        .version("v2")
                        .description("College Communication & Campus Feed API (Announcements, Assignments, News, Dashboard, " +
                                "Discord-style DMs & Groups). WebSocket/STOMP endpoints (/ws, /app/chat.send, /topic/room/{roomId}, " +
                                "/topic/announcements, /topic/assignments, /topic/news) are documented in backend/docs/FRONTEND_API_CONTRACT.md."))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
