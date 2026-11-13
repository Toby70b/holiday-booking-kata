package com.harbourhill.holidays.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("https://www.harbourandhill.co.uk", "https://agents.harbourandhill.co.uk", "http://localhost:3000")
                .allowedMethods("GET", "POST", "PUT", "DELETE");
    }
}
