// --- AI Contribution Weight: [ 90% ] AI Generated / [ 10% ] Human Refactored ---
// Tool: AI coding agent | Prompt Summary: unit test for static faculty assignment mock data
// Verification: runs in `gradlew test` | Confidence: High
package com.bu.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FacultyAssignmentRegistryTest {

    private static final UUID CS701 = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID EE502 = UUID.fromString("66666666-6666-6666-6666-666666666666");

    @Test
    void loadsAssignmentsFromStaticJson() throws Exception {
        FacultyAssignmentRegistry registry = new FacultyAssignmentRegistry(new ObjectMapper());
        registry.load();

        assertTrue(registry.teachesAny("prof_lee", Set.of(CS701)));
        assertFalse(registry.teachesAny("prof_lee", Set.of(EE502)));
        assertFalse(registry.teachesAny("unknown", Set.of(CS701)));
        assertFalse(registry.teachesAny(null, Set.of(CS701)));
    }
}
