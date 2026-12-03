# PHASE 3 SECURITY REMEDIATION & AI TELEMETRY LOG

* **Student Name:** Arshdeep Dhillon
* **Track A (Own Service):** Domain 1: Project Artifact & Repository Indexer
* **Track B (Swapped Service):** Domain 2
* **AI Tools / Models Used (if changed from Phase 2):** Same as Phase 2
* **Telemetry Log Files / Links:** `/.ai_logs/`

---

* ### 1. Defensive Architecture & Crypto Verification (How the Fixes Work)

> Briefly explain how your AI agent implemented your new security controls (asymmetric JWT signature verification,
> row-level BOLA checks, and input sanitization/database locks). Confirm how you manually verified that no hardcoded
> keys
> or weak algorithms were left behind.

The security remediation focused on strengthening JWT authentication, project-level authorization, manuscript
confidentiality, and input validation.

**JWT authentication and cryptographic verification**

I configured Spring Security to use asymmetric JWT signature verification through a trusted JWK Set endpoint. The
application explicitly allows RS256 and ES256 algorithms and validates the token signature, issuer, audience, and
expiration claim. Tokens with missing expiration claims, invalid signatures, incorrect issuers or audiences, and
untrusted `jku` headers are rejected. The application uses the JWT `sub` claim as the caller's identity and the JWT
`roles` claim to determine their assigned roles. The identity used for authorization is obtained from the authenticated
token rather than supplied by the client in the request body.

I reviewed the JWT configuration to verify that the application does not use hardcoded signing secrets, accept weak
algorithms, or trust arbitrary signing keys supplied through token headers. The local mock JWT issuer uses a separate
key pair for development and testing.

**Project-level authorization (BOLA protection)**

The primary resource for Domain 1 is the Project, including its associated artifacts.

Authorization follows the Domain 1 security definition:

- Any authenticated user may read project profiles, artifact metadata, and use the project search endpoint.
- Only project members or users with the `admin` role may update or delete a project or add, update, or delete its
  artifacts.
- Only project members, `admin`, or `faculty_instructor` users associated with the project's course or lab may download
  manuscript files, including individual files and ZIP downloads.
- The creator's JWT `sub` is automatically added as a project member when the project is created.

For project modification, the service checks the authenticated user's identity against the project's stored membership
information before performing the operation. Administrators are permitted to bypass the membership requirement.
Unauthorized modification attempts are rejected consistently using the application's chosen `403 Forbidden` or
`404 Not Found` response policy. The application does not rely solely on endpoint authentication or user-supplied
project ownership information. Authorization is evaluated against the specific project being accessed or modified.

**Application-layer encryption of manuscript files**

Unpublished manuscript content is the designated sensitive field for Domain 1 because it represents confidential
intellectual property. Manuscript file bytes are encrypted in the application before being stored, using authenticated
encryption such as AES-256-GCM. A unique nonce is generated for each encryption operation. The encryption key is
supplied through an environment variable such as `FIELD_ENCRYPTION_KEY`, rather than being hardcoded or committed to
source control. Manuscript content is decrypted only when a caller is authorized to download the file. The same
authorization and decryption rules apply to individual manuscript downloads and ZIP downloads. The stored file hash is
computed from the original plaintext content so that file integrity can be verified independently of the encrypted
representation. Project search and artifact metadata operations do not require manuscript decryption because they
operate on metadata rather than file contents.

**Input validation and database consistency**

Request validation is applied to incoming API data before it is processed by the service layer. This helps reject
malformed or invalid input and reduces the risk of invalid data reaching persistence operations. Transaction boundaries
are used for related database changes so that project and association updates are handled consistently.

---

### 2. Manual Security Verification & Negative Testing Log

> Log the manual exploit re-tests (e.g., forged JWTs, cross-user BOLA attempts) and SAST re-scans you ran by hand to
> prove your Phase 2 CWEs are closed.*

I used negative testing to evaluate whether the application's authentication, authorization, and encryption controls
behave according to the Domain 1 security definition.

**JWT verification tests**

The local mock JWT issuer was used to generate test tokens with different invalid conditions, including expired tokens,
incorrect issuers or audiences, missing expiration claims, invalid signatures, and unsupported `alg: none` tokens. The
expected result is that invalid tokens are rejected by the JWT authentication middleware with `401 Unauthorized`.
Requests to protected endpoints without a JWT must also be rejected.

**Project-level BOLA tests**

The project authorization tests use two different authenticated identities, User A and User B, to verify that
authorization is evaluated against the specific project being modified. The Domain 1 rules distinguish between reading
and modifying resources. An authenticated user is allowed to read another user's project and artifact metadata.
However, that same user must not be allowed to update or delete the project or modify its artifacts unless they are a
project member or an administrator. Additional tests verify that the creator is automatically added as a project member
and that an administrator can perform authorized project-management operations.

**Manuscript download authorization tests**

Manuscript download tests verify that access is restricted to the permitted groups:

- Project members may download manuscript files.
- Administrators may download manuscript files.
- Faculty instructors associated with the project's course or lab may download manuscript files.
- Other authenticated users must be denied manuscript downloads.

The same checks must be applied to individual manuscript downloads and ZIP downloads.

**Application-layer encryption tests**

The encryption tests verify that manuscript file content is stored in encrypted form rather than as plaintext. They also
verify that an authorized download returns the original plaintext file and that unauthorized callers cannot obtain
decrypted manuscript content. The stored file hash is checked against the original plaintext file to verify that
encryption and decryption do not change the file content.

**Static analysis**

Semgrep and SonarQube are used to scan the remediated codebase for security weaknesses. Findings are reviewed to
determine whether previously identified issues have been resolved. Remaining findings are documented rather than
automatically treated as closed.

---

| Date       | Target Endpoint / CWE                                     | Negative Test / Re-Scan Method                                                                                                   | Verified Outcome                                   |
|:-----------|:----------------------------------------------------------|:---------------------------------------------------------------------------------------------------------------------------------|:---------------------------------------------------|
| 2026-11-29 | `POST /api/v1/projects/{projectId}/artifacts/manuscripts` | Authenticated as User A and attempted to modify a project belonging to User B, without project membership.                       | Denied `401`                                       |
| 2026-11-28 | `POST /api/v1/projects/{projectId}/artifacts/manuscripts` | Submitted a forged JWT containing different `sub`.                                                                               | Denied `401`                                       |
| 2026-11-29 | JWT Middleware                                            | Tested expired, incorrect-issuer, incorrect-audience, missing-expiration, and invalid-signature tokens.                          | Invalid tokens rejected                            |
| 2026-11-29 | `GET /api/v1/projects/{id}`                               | Authenticated User A and requested a project created by User B.                                                                  | Allowed (`200 OK`)                                 |
| 2026-11-29 | Project Creation                                          | Created a project using an authenticated user's JWT and checked whether the creator was automatically added as a project member. | Creator's JWT `sub` is stored as a project member. |
