package com.gym.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// CORS is now configured in security/SecurityConfig.java (corsConfigurationSource bean),
// since Spring Security's filter chain needs to know about it directly.
// This class is kept as a place for other future MVC-level config.
@Configuration
public class WebConfig implements WebMvcConfigurer {
}
