// --- AI Contribution Weight: [ 100% ] AI Generated / [ 0% ] Human Refactored ---
package com.bu.service.repositoryindexer.api;

import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class ProjectApi
{
    private ProjectApi()
    {
    }

    public record MemberRequest(
            @NotBlank @Size(max = 255) String memberId,
            @NotBlank @Size(max = 255) String role )
    {
    }

    public record MemberResponse( String memberId, String role )
    {
    }

    public record ProjectRequest(
            @NotBlank @Size(max = 255) String title,
            @Size(max = 5000) String description,
            @Valid @Size(max = 100) List<MemberRequest> members,
            List<UUID> labIds,
            List<UUID> departmentIds,
            List<UUID> courseIds
    )
    {
    }

    public record ProjectResponse(
            UUID id,
            String title,
            String description,
            long createdAt,
            long updatedAt,
            int revisionVersion,
            List<MemberResponse> members,
            List<UUID> labIds,
            List<UUID> departmentIds,
            List<UUID> courseIds
    )
    {
    }

    public record PurgeResponse( int purgedProjectCount )
    {
    }
}
