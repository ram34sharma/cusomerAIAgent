package com.acme.supportagent.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** CORS: only the configured front-end origins may call /api/** from a browser. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AgentProperties agentProperties;

    public WebConfig(AgentProperties agentProperties) {
        this.agentProperties = agentProperties;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(agentProperties.getCorsAllowedOrigins().toArray(new String[0]))
                .allowedMethods("GET", "POST", "DELETE")
                .allowedHeaders("Content-Type", "X-Correlation-Id")
                .exposedHeaders("X-Correlation-Id")
                .maxAge(3600);
    }
}
