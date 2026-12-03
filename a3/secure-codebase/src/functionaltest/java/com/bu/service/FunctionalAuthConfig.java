// --- AI Contribution Weight: [ 90% ] AI Generated / [ 10% ] Human Refactored ---
// Tool: AI coding agent | Prompt Summary: give every functional-test MockMvc request a valid default student JWT
// Verification: all functional tests | Confidence: Medium
package com.bu.service;

import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcBuilderCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** default caller is student "member-001". Tests that need another identity set their own Authorization header. */
@TestConfiguration
class FunctionalAuthConfig
{
    static final String DEFAULT_SUBJECT = "member-001";

    @Bean
    MockMvcBuilderCustomizer defaultAuthorizationHeader()
    {
        return builder -> builder.defaultRequest(
                get( "/" ).header( HttpHeaders.AUTHORIZATION, JwtTestSupport.bearer( DEFAULT_SUBJECT, "student" ) ) );
    }
}
