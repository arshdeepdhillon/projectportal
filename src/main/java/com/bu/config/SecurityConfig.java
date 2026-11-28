/*
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored
 */
package com.bu.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.beans.factory.annotation.Value;

@Configuration
@EnableMethodSecurity
@Profile("!test")
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain( HttpSecurity http ) throws Exception {
        http.csrf( csrf -> csrf.disable() )
                .authorizeHttpRequests( auth -> auth
                        .requestMatchers( "/actuator/health", "/api/v1/labs", "/api/v1/departments", "/api/v1/courses" ).permitAll()
                        .requestMatchers( "/api/v1/**" ).authenticated()
                        .anyRequest().denyAll() )
                .oauth2ResourceServer( oauth -> oauth.jwt( Customizer.withDefaults() ) );
        return http.build();
    }

    @Bean
    JwtDecoder jwtDecoder( @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri ) {
        return NimbusJwtDecoder.withJwkSetUri( jwkSetUri ).build();
    }
}
