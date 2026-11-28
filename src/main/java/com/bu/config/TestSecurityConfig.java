/*
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored
 */
package com.bu.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile("test")
public class TestSecurityConfig {
    @Bean
    SecurityFilterChain testSecurityFilterChain( HttpSecurity http ) throws Exception {
        http.csrf( csrf -> csrf.disable() )
                .authorizeHttpRequests( auth -> auth.anyRequest().permitAll() );
        return http.build();
    }
}
