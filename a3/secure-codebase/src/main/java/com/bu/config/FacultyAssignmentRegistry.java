// --- AI Contribution Weight: [ 90% ] AI Generated / [ 10% ] Human Refactored ---
// Tool: AI coding agent | Prompt Summary: load static faculty course/lab assignments (local mock data) at startup
// Human Modifications: design decision to use a JSON mock-data file loaded on startup
// Verification: FacultyAssignmentRegistryTest, RowLevelSecurityFunctionalTest | Confidence: Medium
package com.bu.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Local static mock data: which faculty subject (JWT sub) teaches which course or lab. Membership is never taken
 * from token claims. Loaded once at startup in every profile; the application fails fast if the file is invalid.
 */
@Component
public class FacultyAssignmentRegistry
{
    static final String RESOURCE = "fixtures/faculty-assignments.json";

    private final ObjectMapper objectMapper;
    private final Map<String, Set<UUID>> unitsBySubject = new HashMap<>();

    public FacultyAssignmentRegistry( ObjectMapper objectMapper )
    {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    void load() throws IOException
    {
        try ( InputStream input = new ClassPathResource( RESOURCE ).getInputStream() )
        {
            Document document = objectMapper.readValue( input, Document.class );
            unitsBySubject.clear();
            for ( Assignment assignment : document.faculty() )
            {
                Set<UUID> units = new java.util.HashSet<>();
                units.addAll( assignment.courseIds() == null ? List.of() : assignment.courseIds() );
                units.addAll( assignment.labIds() == null ? List.of() : assignment.labIds() );
                unitsBySubject.put( assignment.sub(), Set.copyOf( units ) );
            }
        }
    }

    /** True when the subject is assigned to at least one of the given course/lab ids. */
    public boolean teachesAny( String subject, Set<UUID> courseAndLabIds )
    {
        if ( subject == null )
        {
            return false;
        }
        Set<UUID> assigned = unitsBySubject.getOrDefault( subject, Set.of() );
        return courseAndLabIds.stream().anyMatch( assigned::contains );
    }

    record Document( List<Assignment> faculty )
    {
    }

    record Assignment( String sub, List<UUID> courseIds, List<UUID> labIds )
    {
    }
}
