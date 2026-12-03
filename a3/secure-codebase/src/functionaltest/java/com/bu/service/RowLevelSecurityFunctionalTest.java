// --- AI Contribution Weight: [ 90% ] AI Generated / [ 10% ] Human Refactored ---
// Tool: AI coding agent | Prompt Summary: PA3 security functional tests (401, row-level 404/403, encryption at rest, validation)
// Human Modifications: review of expected status codes against README 403/404 convention
// Verification: gradlew functionaltest | Confidence: Medium
package com.bu.service;

import com.bu.repository.ProjectRepository;
import com.bu.service.repositoryindexer.api.ArtifactApi.ManuscriptRequest;
import com.bu.service.repositoryindexer.api.ProjectApi.MemberRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static com.bu.service.FunctionalTestSupport.createProject;
import static com.bu.service.FunctionalTestSupport.projectRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(FunctionalAuthConfig.class)
class RowLevelSecurityFunctionalTest
{
    private static final String OWNER_ROLE = "student";
    private static final String NO_TOKEN = "NoToken";

    @DynamicPropertySource
    static void jwtProperties( DynamicPropertyRegistry registry )
    {
        JwtTestSupport.register( registry );
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearProjects()
    {
        projectRepository.deleteAll();
    }

    // ---- authentication (401) ----

    @Test
    void rejectsMissingAndInvalidTokens() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects" ).header( HttpHeaders.AUTHORIZATION, NO_TOKEN ) )
                .andExpect( status().isUnauthorized() );
        mockMvc.perform( get( "/api/v1/projects" )
                        .header( HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerExpired( "member-001", OWNER_ROLE ) ) )
                .andExpect( status().isUnauthorized() );
        mockMvc.perform( get( "/api/v1/projects" )
                        .header( HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerWrongKey( "member-001", OWNER_ROLE ) ) )
                .andExpect( status().isUnauthorized() );
        mockMvc.perform( get( "/api/v1/projects" )
                        .header( HttpHeaders.AUTHORIZATION,
                                JwtTestSupport.bearerWrongAudience( "member-001", OWNER_ROLE ) ) )
                .andExpect( status().isUnauthorized() );
    }

    @Test
    void referenceEndpointsRequireAuthentication() throws Exception
    {
        for ( String path : List.of( "/api/v1/labs", "/api/v1/departments", "/api/v1/courses" ) )
        {
            mockMvc.perform( get( path ).header( HttpHeaders.AUTHORIZATION, NO_TOKEN ) )
                    .andExpect( status().isUnauthorized() );
            mockMvc.perform( get( path ) ).andExpect( status().isOk() );
        }
    }

    // ---- row-level authorization ----

    @Test
    void otherUserCannotUpdateDeleteOrMutateArtifactsOfAnotherUsersProject() throws Exception
    {
        UUID projectId = createOwnedProject();
        String other = JwtTestSupport.bearer( "other-user", OWNER_ROLE );
        byte[] update = objectMapper.writeValueAsBytes( projectRequest( "Hijack", "x", List.of() ) );

        mockMvc.perform( put( "/api/v1/projects/{id}", projectId )
                        .header( HttpHeaders.AUTHORIZATION, other )
                        .contentType( MediaType.APPLICATION_JSON ).content( update ) )
                .andExpect( status().isNotFound() );
        mockMvc.perform( delete( "/api/v1/projects/{id}", projectId )
                        .header( HttpHeaders.AUTHORIZATION, other ) )
                .andExpect( status().isNotFound() );
        mockMvc.perform( post( "/api/v1/projects/{id}/artifacts/manuscripts", projectId )
                        .header( HttpHeaders.AUTHORIZATION, other )
                        .contentType( MediaType.APPLICATION_JSON ).content( objectMapper.writeValueAsBytes( manuscript() ) ) )
                .andExpect( status().isNotFound() );
    }

    @Test
    void anyAuthenticatedCallerMayReadProjects() throws Exception
    {
        UUID projectId = createOwnedProject();
        mockMvc.perform( get( "/api/v1/projects/{id}", projectId )
                        .header( HttpHeaders.AUTHORIZATION, JwtTestSupport.bearer( "other-user", OWNER_ROLE ) ) )
                .andExpect( status().isOk() );
    }

    @Test
    void manuscriptDownloadIsLimitedToMembersAssignedFacultyAndAdmin() throws Exception
    {
        UUID projectId = createOwnedProject();
        UUID artifactId = createManuscript( projectId );
        uploadAsOwner( projectId, artifactId, "paper.pdf", "secret manuscript".getBytes( StandardCharsets.UTF_8 ) );
        String file = "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file";
        String zip = "/api/v1/projects/{p}/artifacts/manuscripts/download";

        // member (default token), admin, and faculty assigned to the project's course/lab
        mockMvc.perform( get( file, projectId, artifactId ) ).andExpect( status().isOk() );
        for ( String allowed : List.of( JwtTestSupport.bearer( "root", "admin" ),
                JwtTestSupport.bearer( "prof_lee", "faculty_instructor" ) ) )
        {
            mockMvc.perform( get( file, projectId, artifactId ).header( HttpHeaders.AUTHORIZATION, allowed ) )
                    .andExpect( status().isOk() );
            mockMvc.perform( get( zip, projectId ).header( HttpHeaders.AUTHORIZATION, allowed ) )
                    .andExpect( status().isOk() );
        }

        // other student, faculty of a different course/lab, faculty missing from the mock data
        for ( String denied : List.of( JwtTestSupport.bearer( "other-user", OWNER_ROLE ),
                JwtTestSupport.bearer( "prof_kim", "faculty_instructor" ),
                JwtTestSupport.bearer( "prof_unknown", "faculty_instructor" ) ) )
        {
            mockMvc.perform( get( file, projectId, artifactId ).header( HttpHeaders.AUTHORIZATION, denied ) )
                    .andExpect( status().isNotFound() );
            mockMvc.perform( get( zip, projectId ).header( HttpHeaders.AUTHORIZATION, denied ) )
                    .andExpect( status().isNotFound() );
        }
    }

    @Test
    void facultyRoleAloneDoesNotGrantMutation() throws Exception
    {
        UUID projectId = createOwnedProject();
        mockMvc.perform( delete( "/api/v1/projects/{id}", projectId )
                        .header( HttpHeaders.AUTHORIZATION, JwtTestSupport.bearer( "prof_lee", "faculty_instructor" ) ) )
                .andExpect( status().isNotFound() );
    }

    @Test
    void purgeIsAdminOnly() throws Exception
    {
        mockMvc.perform( post( "/api/v1/projects/purge" ) ).andExpect( status().isForbidden() );
        mockMvc.perform( post( "/api/v1/projects/purge" )
                        .header( HttpHeaders.AUTHORIZATION, JwtTestSupport.bearer( "prof_lee", "faculty_instructor" ) ) )
                .andExpect( status().isForbidden() );
        mockMvc.perform( post( "/api/v1/projects/purge" )
                        .header( HttpHeaders.AUTHORIZATION, JwtTestSupport.bearer( "root", "admin" ) ) )
                .andExpect( status().isOk() );
    }

    // ---- application-layer encryption ----

    @Test
    void manuscriptBytesAreEncryptedAtRestAndDecryptedForAuthorizedCaller() throws Exception
    {
        UUID projectId = createOwnedProject();
        UUID artifactId = createManuscript( projectId );
        byte[] plaintext = "TOP-SECRET-UNPUBLISHED-MANUSCRIPT".getBytes( StandardCharsets.UTF_8 );
        uploadAsOwner( projectId, artifactId, "paper.pdf", plaintext );

        byte[] stored = jdbcTemplate.queryForObject(
                "select file_content from manuscript_file_contents", byte[].class );

        assertThat( stored ).isNotNull().isNotEqualTo( plaintext );
        assertThat( new String( stored, StandardCharsets.ISO_8859_1 ) ).doesNotContain( "TOP-SECRET" );
        assertThat( stored.length ).isGreaterThan( plaintext.length );
        byte[] downloaded = mockMvc.perform( get(
                        "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, artifactId ) )
                .andExpect( status().isOk() ).andReturn().getResponse().getContentAsByteArray();
        assertThat( downloaded ).isEqualTo( plaintext );
    }

    @Test
    void sameContentUploadedTwiceProducesDifferentCiphertext() throws Exception
    {
        UUID projectId = createOwnedProject();
        byte[] plaintext = "identical content".getBytes( StandardCharsets.UTF_8 );
        uploadAsOwner( projectId, createManuscript( projectId ), "a.pdf", plaintext );
        uploadAsOwner( projectId, createManuscript( projectId ), "b.pdf", plaintext );

        List<byte[]> rows = jdbcTemplate.queryForList( "select file_content from manuscript_file_contents", byte[].class );

        assertThat( rows ).hasSize( 2 );
        assertThat( Arrays.equals( rows.get( 0 ), rows.get( 1 ) ) ).isFalse();
    }

    // ---- input validation (400) ----

    @Test
    void rejectsMalformedWritePayloads() throws Exception
    {
        byte[] blankTitle = objectMapper.writeValueAsBytes( projectRequest( "", "x", List.of() ) );
        mockMvc.perform( post( "/api/v1/projects" ).contentType( MediaType.APPLICATION_JSON ).content( blankTitle ) )
                .andExpect( status().isBadRequest() );

        UUID projectId = createOwnedProject();
        mockMvc.perform( post( "/api/v1/projects/{id}/artifacts/repositories", projectId )
                        .contentType( MediaType.APPLICATION_JSON )
                        .content( "{\"repoUrl\":\"javascript:alert(1)\"}" ) )
                .andExpect( status().isBadRequest() );
    }

    @Test
    void zipEntryNamesNeverContainPathTraversal() throws Exception
    {
        UUID projectId = createOwnedProject();
        uploadAsOwner( projectId, createManuscript( projectId ), "../../evil.pdf", "x".getBytes( StandardCharsets.UTF_8 ) );

        byte[] zipBytes = mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/download", projectId ) )
                .andExpect( status().isOk() ).andReturn().getResponse().getContentAsByteArray();
        try ( java.util.zip.ZipInputStream zip = new java.util.zip.ZipInputStream(
                new java.io.ByteArrayInputStream( zipBytes ) ) )
        {
            java.util.zip.ZipEntry entry;
            while ( (entry = zip.getNextEntry()) != null )
            {
                assertThat( entry.getName() ).doesNotContain( ".." ).doesNotStartWith( "/" ).doesNotContain( "\\" );
            }
        }
    }

    // ---- helpers ----

    private UUID createOwnedProject() throws Exception
    {
        return UUID.fromString( createProject( mockMvc, objectMapper, projectRequest(
                "Secured project", "owned by member-001", List.of( new MemberRequest( "member-001", "student" ) )
        ) ).get( "id" ).asText() );
    }

    private ManuscriptRequest manuscript()
    {
        return new ManuscriptRequest( "Secured manuscript", "abstract", List.of( "Author" ), List.of( "k" ), 2026, null );
    }

    private UUID createManuscript( UUID projectId ) throws Exception
    {
        byte[] response = mockMvc.perform( post( "/api/v1/projects/{id}/artifacts/manuscripts", projectId )
                        .contentType( MediaType.APPLICATION_JSON ).content( objectMapper.writeValueAsBytes( manuscript() ) ) )
                .andExpect( status().isCreated() ).andReturn().getResponse().getContentAsByteArray();
        return UUID.fromString( objectMapper.readTree( response ).get( "id" ).asText() );
    }

    private void uploadAsOwner( UUID projectId, UUID artifactId, String filename, byte[] content ) throws Exception
    {
        mockMvc.perform( multipart( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, artifactId )
                        .file( new MockMultipartFile( "file", filename, MediaType.APPLICATION_PDF_VALUE, content ) ) )
                .andExpect( status().isCreated() );
    }
}
