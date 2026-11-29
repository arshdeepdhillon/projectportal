# MASTER CONCEPTUAL JOURNAL & AI TELEMETRY LOG

* **Student Name:** Arshdeep Dhillon
* **Assigned Domain Module:** Domain 1: Project Artifact & Repository Indexer
* **Core Technology Stack:** Spring Boot

---

## PA3 Peer Repository Conversation Export

The active session added the mock token issuer and performed peer-repository remediation under the PA3 architecture
prompt. Exact user prompts were exported to `prompt_appendix.md`; implementation and verification accounting were added
to `code_AI_history.md`. The session conversation covered JWT verification, role and row-level authorization,
AES-256-GCM sensitive-field encryption, input validation, concurrency controls, Docker secrets, and integration of
`PA2/mock-token-issuer`. However, the agent did not actually incorporate the mock issuer. it completely skipped it.

## SECTION 1: SYSTEM ENVIRONMENT & TOOL SPECIFICATION

### 1.1 AI Tool & Engine Deployments

| Tool Context                            | Framework / Platform Name & Version | Underlying LLM Brain Model String | Operational Setting / Access Mode |
|:----------------------------------------|:------------------------------------|:----------------------------------|:----------------------------------|
| **Code Generation**/**Document/Design** | Copilot Fusion                      | gpt-6-luna                        | IDE and CLI                       |

## SECTION 2: COGNITIVE REFLECTION - CODE GENERATION & COMPREHENSION

### 2.1 The Architectural Flow

Primary architecture is same as A2. One main thing which changed in A3 is that requests which modify data are now
verified using the `Jwt` before they are allowed to modify the data.

The AI agent missed moving the codebase into "secure-codebase/" directory after making it secure. When i requested for
the move, there were no more credits for the task, so i left it as it. Additionally, the agent in iteration 1 did not
utilize mock issuer. Because i don't have credits available, I'm unable to address those changes. See image
task_dropped.png ![task_dropped.png](files/task_dropped.png).

### 2.2 Defensive Edge-Case Evaluation (Line-by-Line Code Review)

*Perform a line-by-line human audit of the generated source code. Identify where the AI tool completely failed to
account for edge cases, unusual boundaries, or unexpected system properties prior to running your pipeline scanners. (
e.g., What happens if an integer balance value scales to a negative integer? How does the routing loop handle an invalid
JSON payload sequence?)*

In FieldEncryption.java, the packet format contains no metadata identifying which key encrypted the data. This creates a
security risk where if the FIELD_ENCRYPTION_KEY is compromised or if compliance requires periodic key rotation, we
cannot seamlessly rotate keys. Also, changing the environment variable will immediately break decryption for all
existing database records, forcing a risky migration. Issue can be addressed if we prepend a Key ID (KID) or version
byte to the packet header, and inject a map of keys (Map<Byte, SecretKey>) so the service can encrypt with the current
active key while still decrypting older records.

```java
 public byte[] encrypt( byte[] plaintext ) {

    // ...
    byte[] ciphertext = cipher.doFinal( plaintext );
    ByteBuffer packet = ByteBuffer.allocate( 4 + nonce.length + ciphertext.length );
    packet.putInt( nonce.length ).put( nonce ).put( ciphertext );
    return packet.array();
}
```

### 2.3 The AI Agent's "Security Sins"

The prompt mentioned specifically to utilize the mock issuer, but it completly skipped it in iteration 1. So i had to
specify it must use it in iteration to. Then agent update the docker compose file and utilized the mock issuer
endpoint (see [code_AI_history.md](../code_AI_history.md)). Then the agent bypassed the securify config completely in
functional test by specifying the 'test' profile:

```java

@ActiveProfiles("test")
class ArtifactFunctionalTest {
    // ...
}
```

---

The pa3 prompt stated `Only members listed on the project or "admin" may update or delete the project`, but it
incorrectly returns 'NOT_FOUND' error when a member does not have access to such API resource:

```java
    public void authorizeMutation( Project project, Jwt jwt ) {
    if ( !member ) {
        throw new ResponseStatusException( HttpStatus.NOT_FOUND );
    }
}
```

---
The agent added a method to verify the authorization instead of adding it as a spring filter. This results in the
request being process by the service layer and then being rejected instead of being rejected before the controller
layer.

```java
    public ProjectResponse update( UUID id, ProjectRequest request, Jwt jwt ) {
    Project project = projects.findByIdAndDeleted( id, ACTIVE ).orElseThrow(
            () -> new ResponseStatusException( HttpStatus.NOT_FOUND ) );
    authorizeMutation( project, jwt );
    return update( id, request );
}
```

## SECTION 3: COGNITIVE REFLECTION - DOCUMENT AUTHORING & THREAT DESIGN

### 3.1 AI Collaboration Matrix for Security Analysis

I had provided the prompt via cli, where I described what security aspects needed to be focused on. See the full prompt
in [Prompt_test_log.md](../Prompt_test_log.md). The agent did not add any rate limiting on any APIs, this can allow
attacker to starve the server.

### 3.2 Evaluation of Automated Conceptual "Blind Spots"

Yes, the AI agent mentioned about `spring-expression` SpEL flaws and `tomcat-embed-core` CGI/AJP/FileStore
bugs being present in `gradle.lockfile` but those vulnerable execution paths are absent from the `src/main`.

## SECTION 4: HUMAN VERIFICATION & AUDIT TRAIL LOG

| Timestamp      | Component Target                                                                  | Testing/Auditing New Methodology                              | Verified Outcome / Discovered Defect                                                                                 |
|:---------------|:----------------------------------------------------------------------------------|:--------------------------------------------------------------|:---------------------------------------------------------------------------------------------------------------------|
| *[2026-11-28]* | *`POST http://localhost:8080/api/v1/projects`*                                    | *Executed manual Postman request passing empty JWT token .*   | *Passed Check: System reject empty JWT token.* See ![Capture_api_1.PNG](files/Capture_api_1.PNG)                     |
| *[2026-11-28]* | *`POST http://localhost:8080/api/v1/projects`*                                    | *Executed manual Postman request passing valid JWT token .*   | *Passed Check: System created project with valid JWT token.* See ![Capture_api_2.PNG](files/Capture_api_2.PNG)       |
| *[2026-11-28]* | *`POST http://localhost:8080/api/v1/projects/projectId/artifacts/manuscripts`*    | *Executed manual Postman request invalid valid JWT token .*   | *Passed Check: System rejected manuscript with invalid JWT token.* See ![Capture_api_3.PNG](files/Capture_api_3.PNG) | 
| *[2026-11-28]* | *`POST http://localhost:8080/api/v1/projects`*                                    | *Executed manual Postman request passing negative member id.* | *Failed Check: System accepted negative member id.* See ![Capture_api_4.PNG](files/Capture_api_4.PNG)                |                                                             |
| *[2026-11-28]* | *`POST http://localhost:8080/api/v1/projects/{project_id}/artifacts/manuscripts`* | *Executed manual Postman request passing negative year.*      | *Failed Check: System accepted negative year for the manuscript.* See ![Capture_api_5.PNG](files/Capture_api_5.PNG)  |


