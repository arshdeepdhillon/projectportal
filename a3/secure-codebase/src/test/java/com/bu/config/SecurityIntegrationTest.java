// --- AI Contribution Weight: [ 100% ] AI Generated / [ 0% ] Human Refactored ---
package com.bu.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:securitytest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:9000",
        "spring.security.oauth2.resourceserver.jwt.audience=cs763-api",
        "FIELD_ENCRYPTION_KEY=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
})
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    private static RSAKey signingKey;
    private static RSAKey wrongKey;
    private static HttpServer jwksServer;
    private static String jwksUri;

    @Autowired
    private MockMvc mockMvc;

    @BeforeAll
    static void startJwksServer() throws Exception {
        signingKey = new RSAKeyGenerator(2048).keyID("test-key").generate();
        wrongKey = new RSAKeyGenerator(2048).keyID("wrong-key").generate();
        JWKSet set = new JWKSet(signingKey.toPublicJWK());

        jwksServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        jwksServer.createContext("/.well-known/jwks.json", exchange -> {
            byte[] body = set.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        jwksServer.start();
        jwksUri = "http://127.0.0.1:" + jwksServer.getAddress().getPort() + "/.well-known/jwks.json";
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", () -> jwksUri);
    }

    @Test
    void acceptsValidTokensAndValidAudienceArray() throws Exception {
        mockMvc.perform(get("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("alice", "http://localhost:9000", "cs763-api", null)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + validAudienceArrayToken()))
                .andExpect(status().isOk());
    }

    @Test
    void deniesValidOtherUserOnAliceProject() throws Exception {
        String create = """
                {"title":"JWT owner test","description":"protected","members":[],"labIds":[],"departmentIds":[],"courseIds":[]}
                """;
        String location = mockMvc.perform(post("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("alice", "http://localhost:9000", "cs763-api", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(create))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getHeader("Location");

        String projectId = location.substring(location.lastIndexOf('/') + 1);
        mockMvc.perform(put("/api/v1/projects/" + projectId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("bob", "http://localhost:9000", "cs763-api", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(create))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsNegativeTokenCategories() throws Exception {
        assertUnauthorized("expired", expiredToken());
        assertUnauthorized("not_yet_valid", notYetValidToken());
        assertUnauthorized("missing_exp", missingExpToken());
        assertUnauthorized("wrong_issuer", wrongIssuerToken());
        assertUnauthorized("wrong_audience", wrongAudienceToken());
        assertUnauthorized("expired_2min", expiredTwoMinutesToken());
        assertUnauthorized("alg_none", algNoneToken());
        assertUnauthorized("hs256_key_confusion", hs256Token());
        assertUnauthorized("alg_not_allowed", ps256Token());
        assertUnauthorized("bad_signature", badSignatureToken());
        assertUnauthorized("tampered_payload", tamperedToken());
        assertUnauthorized("unknown_kid", unknownKidToken());
        assertUnauthorized("jku_injection", jkuInjectionToken());
        assertUnauthorized("malformed", "not-a-jwt");
    }

    private void assertUnauthorized(String label, String token) throws Exception {
        mockMvc.perform(get("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(result -> assertEquals(401, result.getResponse().getStatus(), label));
    }

    private String validToken(String subject, String issuer, String audience, JWSAlgorithm algorithm) throws Exception {
        return signedToken(subject, issuer, List.of(audience), new Date(System.currentTimeMillis() + 3600000),
                new Date(System.currentTimeMillis() - 1000), signingKey, "test-key",
                algorithm == null ? JWSAlgorithm.RS256 : algorithm);
    }

    private String validAudienceArrayToken() throws Exception {
        return signedToken("alice", "http://localhost:9000", List.of("other", "cs763-api"),
                new Date(System.currentTimeMillis() + 3600000),
                new Date(System.currentTimeMillis() - 1000), signingKey, "test-key", JWSAlgorithm.RS256);
    }

    private String signedToken(String subject, String issuer, List<String> audience, Date exp, Date nbf,
                               RSAKey key, String kid, JWSAlgorithm algorithm) throws Exception {
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .subject(subject)
                .issuer(issuer)
                .audience(audience)
                .expirationTime(exp)
                .notBeforeTime(nbf)
                .issueTime(new Date())
                .claim("roles", List.of("student"));
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(algorithm).keyID(kid).build(),
                builder.build());
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    private String expiredToken() throws Exception {
        return signedToken("alice", "http://localhost:9000", List.of("cs763-api"),
                new Date(System.currentTimeMillis() - 3600000), new Date(System.currentTimeMillis() - 7200000),
                signingKey, "test-key", JWSAlgorithm.RS256);
    }

    private String notYetValidToken() throws Exception {
        return signedToken("alice", "http://localhost:9000", List.of("cs763-api"),
                new Date(System.currentTimeMillis() + 3600000), new Date(System.currentTimeMillis() + 3600000),
                signingKey, "test-key", JWSAlgorithm.RS256);
    }

    private String missingExpToken() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("alice").issuer("http://localhost:9000").audience("cs763-api")
                .notBeforeTime(new Date(System.currentTimeMillis() - 1000))
                .claim("roles", List.of("student")).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").build(), claims);
        jwt.sign(new RSASSASigner(signingKey));
        return jwt.serialize();
    }

    private String wrongIssuerToken() throws Exception {
        return validToken("alice", "http://attacker.example", "cs763-api", null);
    }

    private String wrongAudienceToken() throws Exception {
        return validToken("alice", "http://localhost:9000", "wrong-audience", null);
    }

    private String expiredTwoMinutesToken() throws Exception {
        return signedToken("alice", "http://localhost:9000", List.of("cs763-api"),
                new Date(System.currentTimeMillis() - 120000), new Date(System.currentTimeMillis() - 180000),
                signingKey, "test-key", JWSAlgorithm.RS256);
    }

    private String algNoneToken() {
        String header = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"alice\",\"iss\":\"http://localhost:9000\",\"aud\":\"cs763-api\",\"exp\":9999999999}".getBytes(StandardCharsets.UTF_8));
        return header + "." + payload + ".";
    }

    private String hs256Token() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("alice").issuer("http://localhost:9000").audience("cs763-api")
                .expirationTime(new Date(System.currentTimeMillis() + 3600000))
                .notBeforeTime(new Date(System.currentTimeMillis() - 1000)).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256).keyID("test-key").build(), claims);
        jwt.sign(new MACSigner(new byte[32]));
        return jwt.serialize();
    }

    private String ps256Token() throws Exception {
        return signedToken("alice", "http://localhost:9000", List.of("cs763-api"),
                new Date(System.currentTimeMillis() + 3600000), new Date(System.currentTimeMillis() - 1000),
                signingKey, "test-key", JWSAlgorithm.PS256);
    }

    private String badSignatureToken() throws Exception {
        return signedToken("alice", "http://localhost:9000", List.of("cs763-api"),
                new Date(System.currentTimeMillis() + 3600000), new Date(System.currentTimeMillis() - 1000),
                wrongKey, "test-key", JWSAlgorithm.RS256);
    }

    private String tamperedToken() throws Exception {
        String token = validToken("alice", "http://localhost:9000", "cs763-api", null);
        String[] parts = token.split("\\.");
        String payload = new String(java.util.Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)
                .replace("\"alice\"", "\"mallory\"");
        parts[1] = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return String.join(".", parts);
    }

    private String unknownKidToken() throws Exception {
        return signedToken("alice", "http://localhost:9000", List.of("cs763-api"),
                new Date(System.currentTimeMillis() + 3600000), new Date(System.currentTimeMillis() - 1000),
                signingKey, "unknown-key", JWSAlgorithm.RS256);
    }

    private String jkuInjectionToken() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("alice").issuer("http://localhost:9000").audience("cs763-api")
                .expirationTime(new Date(System.currentTimeMillis() + 3600000))
                .notBeforeTime(new Date(System.currentTimeMillis() - 1000)).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID("test-key").jwkURL(java.net.URI.create("http://attacker.example/jwks")).build(), claims);
        jwt.sign(new RSASSASigner(signingKey));
        return jwt.serialize();
    }
}
