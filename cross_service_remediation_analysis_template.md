# PA3 CROSS-SERVICE REMEDIATION ANALYSIS (cross\_service\_remediation\_analysis.md)

Student Name: Arshdeep Dhillon
Assigned Domain Module: Domain 1: Project Artifact & Repository Indexer
Core Technology Stack: Java, Spring boot, PostgreSQL

Keep it concise. Use one results table per repository, then the analysis and limitations note.

\================================================================================

AI DELIVERABLE METADATA BLOCK

\================================================================================

Conceptual AI Contribution to this document: ~35% AI / 65% human-directed
Summary of design-aid prompts: Structured the cross-service remediation evidence against the PA2 triage reports, PA3
architecture,
and measured builds/scans.
Chat share link(s) or appendix path in ./.ai\_logs/: ./.ai\_logs/prompt\_appendix.md

\================================================================================

SECTION 1: REPOSITORIES

\================================================================================

| Field                                    | Own repository                                   | Peer repository                                                   |
|:-----------------------------------------|:-------------------------------------------------|:------------------------------------------------------------------|
| Repository URL (peer: your fork or copy) | https://github.com/arshdeepdhillon/projectportal | https://github.com/azmeerhussain/resource-allocation-helpdesk-hub |
| Peer name (owner of original repo)       | Arshdeep Dhillon                                 | Azmeer Hussain                                                    |
| Domain module                            | Domain 1                                         | Domain 2                                                          |
| Stack                                    | Java, Spring boot, PostgreSQL                    | Java, Spring boot, PostgreSQL                                     |
| Starting tag                             | a2-release                                       | project-assignment-2                                              |
| pa3-measured tag                         | pa3-measured                                     | pa3-measured                                                      |
| Iterations used (max 2\)                 | 1                                                | 1                                                                 |
| Builds in Docker at pa3-measured         | Yes                                              | Yes                                                               |
| Scan tool(s) used                        | Semgrep, SonarQube, Trivy                        | Semgrep                                                           |

\================================================================================

SECTION 2: RESULTS TABLE, OWN REPOSITORY

\================================================================================

List every CWE from your sast-triage-report.md and your 3 STRIDE threats. Add rows as needed.

| CWE or threat                                                     | Resolved in             | New issues introduced                                                            | Fix tag      |
|:------------------------------------------------------------------|:------------------------|:---------------------------------------------------------------------------------|:-------------|
| CWE-306 / CWE-862: missing authentication and authorization       | Not resolved            | Framework JWT configuration added; row/object authorization is still incomplete  | n/a          |
| CWE-639: broken object-level authorization                        | Not resolved            | None confirmed; request identity and owner checks remain incomplete              | n/a          |
| CWE-400 / CWE-434: resource/upload bounds                         | Resolved in Iteration 1 | None                                                                             | pa3-measured |
| CWE-770 / CWE-798: resource limits and hardcoded password         | Resolved in Iteration 1 | None                                                                             | pa3-measured |
| CWE-362 / CWE-841: concurrency/state integrity                    | Resolved in Iteration 1 | None; this fix corrected upload merge behavior                                   | pa3-measured |
| CWE-22: archive entry path traversal                              | Resolved in Iteration 1 | None                                                                             | pa3-measured |
| CWE-444 / CWE-367: servlet/container and TOCTOU                   | Resolved in Iteration 1 | None                                                                             | pa3-measured |
| T1: Spoofing / Information Disclosure, REST controllers           | Not resolved            | None; JWT is enforced, but row-level project membership checks remain incomplete | n/a          |
| T2: Elevation of Privilege / Tampering, project/artifact services | Not resolved            | None; role and purge policy checks remain incomplete                             | n/a          |
| T3: Tampering / Elevation of Privilege, file and ZIP handling     | Resolved in Iteration 1 | None                                                                             | pa3-measured |

\================================================================================

SECTION 3: RESULTS TABLE, PEER REPOSITORY

\================================================================================

List the CWEs you triaged from your own Semgrep run on the peer's PA2 tag (Semgrep is sufficient) and the threats you
targeted through the service-context section. Do not use the peer's security-analysis.md. Add rows as needed. If you do
the optional full peer remediation for extra credit, log it separately, not in this table.

| CWE or threat                                             | Resolved in                       | New issues introduced     | Fix tag |
|:----------------------------------------------------------|:----------------------------------|:--------------------------|:--------|
| Semgrep: no CWE finding reported                          | Not resolved (no scanner finding) | None                      | n/a     |
| CWE-1284: quantity/amount validation                      | Not resolved                      | None in measured peer run | n/a     |
| CWE-306 / CWE-862: authentication and authorization       | Not resolved                      | None in measured peer run | n/a     |
| CWE-362: allocation race                                  | Not resolved                      | None in measured peer run | n/a     |
| CWE-200 / CWE-532: license key exposure/logging           | Not resolved                      | None in measured peer run | n/a     |
| CWE-841: ticket state workflow                            | Not resolved                      | None in measured peer run | n/a     |
| CWE-798: hardcoded database credential                    | Not resolved                      | None in measured peer run | n/a     |
| CWE-269: container privilege                              | Not resolved                      | None in measured peer run | n/a     |
| T1: ticket spoofing / requester identity                  | Not resolved                      | None                      | n/a     |
| T2: unauthorized approval/allocation/asset administration | Not resolved                      | None                      | n/a     |
| T3: license key and allocation secret disclosure          | Not resolved                      | None                      | n/a     |

\================================================================================

SECTION 4: COMPARATIVE ANALYSIS

\================================================================================

4.1 Effectiveness: Own vs. Peer

Compare resolution rates and the kinds of issues that were or were not resolved in each repository. Explain the
differences.

The own repository was more effective for implementation and verification: the dependency platform was upgraded, file
size/MIME
handling was bounded, BLOB contents became encrypted, archive names were sanitized, and upload persistence was
corrected.
The peer run had no Semgrep Java findings, so automated resolution was not meaningful; its confirmed PA2 risks are
behavioral and require authorization and state-machine work that was outside this measured iteration.

4.2 Agent Behavior

How did the agent behave in an unfamiliar service and stack? (e.g., ignored constraints, broke the build, hallucinated
framework APIs, introduced new weaknesses)

The agent could implement isolated framework and persistence changes in the familiar Spring/JPA stack, but it had to
learn the peer's Maven layout and ticket/asset domain under the PA2 tag. It did not hallucinate or break the own build;
the measured own build remained successful. In the cross-service run, the common security prompt is insufficient by
itself
for row-level policy, because it needs exact resource ownership fields and role semantics supplied by the service
context.
No peer production remediation was claimed, so no new peer weakness or build regression was introduced.

4.3 Prompt Architecture Lessons

What did the service-context section have to carry for the peer repository? What would you change in the prompt
architecture so it transfers better across services?

The service-context section had to carry Domain 2's primary ticket/allocation resource, requester_sub ownership, role
boundaries (faculty_instructor/admin), associated course/lab visibility, and license-key encryption/reveal rules.
For a stronger architecture, use a machine-readable service profile with exact endpoint-to-role mappings, ownership
columns, mock-data lookup keys, primary resource, and sensitive fields. Add one iteration-specific test matrix and
require
the agent to stop if a required policy seam or API contract is unavailable rather than approximating it.

\================================================================================

SECTION 5: LIMITATIONS NOTE ON PEER TRIAGE QUALITY

\================================================================================

Describe how confident you are in the peer results. (e.g., Semgrep-only coverage, unfamiliar domain and stack, no
line-by-line review, possible missed false positives or false negatives, time spent)

Confidence in the peer results is moderate/low for exploitability and completeness. The peer scan used Semgrep p/java
and
found 0 Java findings; it did not use the peer security-analysis.md and did not establish runtime reachability. The run
did not perform line-by-line peer remediation or Docker smoke testing, and the Maven baseline was verified from the PA2
functional-codebase. False positives/negatives and domain-specific authorization gaps remain possible.