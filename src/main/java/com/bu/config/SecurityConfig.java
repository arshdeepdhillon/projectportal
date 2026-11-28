// --- AI Contribution Weight: [ 100% ] AI Generated / [ 0% ] Human Refactored ---
package com.bu.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.beans.factory.annotation.Value;

import java.util.ArrayList;
import java.util.List;
import java.util.Collection;

@Configuration
@EnableMethodSecurity
@Profile("!test")
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain( HttpSecurity http ) throws Exception {
        http.csrf( csrf -> csrf.disable() )
                .sessionManagement( session -> session.sessionCreationPolicy( SessionCreationPolicy.STATELESS ) )
                .authorizeHttpRequests( auth -> auth
                        .requestMatchers( "/actuator/health", "/api/v1/labs", "/api/v1/departments", "/api/v1/courses" ).permitAll()
                        .requestMatchers( "/api/v1/**" ).authenticated()
                        .anyRequest().denyAll() )
                .oauth2ResourceServer( oauth -> oauth.jwt( jwt -> jwt
                        .jwtAuthenticationConverter( jwtAuthenticationConverter() ) ) );
        return http.build();
    }

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer,
            @Value("${spring.security.oauth2.resourceserver.jwt.audience}") String audience ) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri( jwkSetUri )
                .jwsAlgorithm( SignatureAlgorithm.RS256 )
                .jwsAlgorithm( SignatureAlgorithm.ES256 )
                .build();

        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> jwt.getAudience() != null
                && jwt.getAudience().contains( audience )
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(
                        new OAuth2Error( "invalid_token", "Invalid audience", null ) );
        OAuth2TokenValidator<Jwt> expirationValidator = jwt -> jwt.getExpiresAt() != null
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(
                        new OAuth2Error( "invalid_token", "exp is required", null ) );
        OAuth2TokenValidator<Jwt> headerValidator = jwt -> jwt.getHeaders().containsKey( "jku" )
                ? OAuth2TokenValidatorResult.failure(
                        new OAuth2Error( "invalid_token", "JKU headers are rejected", null ) )
                : OAuth2TokenValidatorResult.success();

        decoder.setJwtValidator( new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer( issuer ),
                audienceValidator,
                expirationValidator,
                headerValidator ) );
        return decoder;
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter( jwt -> {
            List<org.springframework.security.core.GrantedAuthority> authorities = new ArrayList<>();
            Collection<?> roles = jwt.getClaimAsStringList( "roles" );
            if ( roles != null ) {
                roles.stream()
                        .map( Object::toString )
                        .map( role -> role.startsWith( "ROLE_" ) ? role : "ROLE_" + role )
                        .map( SimpleGrantedAuthority::new )
                        .forEach( authorities::add );
            }
            Collection<?> scopes = jwt.getClaimAsStringList( "scope" );
            if ( scopes == null ) {
                String scope = jwt.getClaimAsString( "scope" );
                scopes = scope == null ? List.of() : List.of(scope.split("\\s+"));
            }
            if ( scopes != null ) {
                scopes.stream()
                        .map( Object::toString )
                        .map( scope -> "SCOPE_" + scope )
                        .map( SimpleGrantedAuthority::new )
                        .forEach( authorities::add );
            }
            return authorities;
        } );
        return converter;
    }
}
