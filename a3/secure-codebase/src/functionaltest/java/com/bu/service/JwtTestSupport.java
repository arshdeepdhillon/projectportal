// --- AI Contribution Weight: [ 90% ] AI Generated / [ 10% ] Human Refactored ---
// Tool: AI coding agent | Prompt Summary: functional-test helper that mints real RS256 JWTs and serves a local JWKS
// Verification: used by all functional tests (real SecurityConfig, no auth bypass) | Confidence: Medium
package com.bu.service;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.springframework.test.context.DynamicPropertyRegistry;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

/** Starts one local JWKS endpoint per JVM and issues tokens signed by its key (or by a wrong key). */
final class JwtTestSupport
{
    static final String ISSUER = "http://localhost:9000";
    static final String AUDIENCE = "cs763-api";

    private static final RSAKey SIGNING_KEY;
    private static final RSAKey WRONG_KEY;
    private static final String JWKS_URI;

    static
    {
        try
        {
            SIGNING_KEY = new RSAKeyGenerator( 2048 ).keyID( "functional-key" ).generate();
            WRONG_KEY = new RSAKeyGenerator( 2048 ).keyID( "functional-key" ).generate();
            byte[] body = new JWKSet( SIGNING_KEY.toPublicJWK() ).toString().getBytes( StandardCharsets.UTF_8 );
            HttpServer server = HttpServer.create( new InetSocketAddress( "127.0.0.1", 0 ), 0 );
            server.createContext( "/.well-known/jwks.json", exchange ->
            {
                exchange.getResponseHeaders().set( "Content-Type", "application/json" );
                exchange.sendResponseHeaders( 200, body.length );
                exchange.getResponseBody().write( body );
                exchange.close();
            } );
            server.setExecutor( null );
            server.start();
            JWKS_URI = "http://127.0.0.1:" + server.getAddress().getPort() + "/.well-known/jwks.json";
        }
        catch ( JOSEException | IOException e )
        {
            throw new ExceptionInInitializerError( e );
        }
    }

    private JwtTestSupport()
    {
    }

    static void register( DynamicPropertyRegistry registry )
    {
        registry.add( "spring.security.oauth2.resourceserver.jwt.jwk-set-uri", () -> JWKS_URI );
        registry.add( "spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> ISSUER );
        registry.add( "spring.security.oauth2.resourceserver.jwt.audience", () -> AUDIENCE );
    }

    static String bearer( String subject, String... roles )
    {
        return "Bearer " + token( subject, SIGNING_KEY, ISSUER, AUDIENCE, 3600, roles );
    }

    static String bearerWrongKey( String subject, String... roles )
    {
        return "Bearer " + token( subject, WRONG_KEY, ISSUER, AUDIENCE, 3600, roles );
    }

    static String bearerExpired( String subject, String... roles )
    {
        return "Bearer " + token( subject, SIGNING_KEY, ISSUER, AUDIENCE, -3600, roles );
    }

    static String bearerWrongAudience( String subject, String... roles )
    {
        return "Bearer " + token( subject, SIGNING_KEY, ISSUER, "other-api", 3600, roles );
    }

    private static String token( String subject, RSAKey key, String issuer, String audience, int ttlSeconds,
                                 String... roles )
    {
        try
        {
            long now = System.currentTimeMillis();
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject( subject )
                    .issuer( issuer )
                    .audience( audience )
                    .issueTime( new Date( now - 120_000 ) )
                    .expirationTime( new Date( now + ttlSeconds * 1000L ) )
                    .claim( "roles", List.of( roles ) )
                    .build();
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder( JWSAlgorithm.RS256 ).keyID( key.getKeyID() ).build(), claims );
            jwt.sign( new RSASSASigner( key ) );
            return jwt.serialize();
        }
        catch ( JOSEException e )
        {
            throw new IllegalStateException( e );
        }
    }
}
