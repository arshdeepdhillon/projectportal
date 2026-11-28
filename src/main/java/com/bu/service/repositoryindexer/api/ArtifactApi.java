// --- AI Contribution Weight: [ 100% ] AI Generated / [ 0% ] Human Refactored ---
package com.bu.service.repositoryindexer.api;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ArtifactApi
{
    private ArtifactApi()
    {
    }

    public interface ArtifactResponse
    {
        UUID id();

        UUID projectId();

        String artifactType();
    }

    public record GitRepositoryRequest(
            @Pattern(regexp = "https://[^\\s]+|git://[^\\s]+|ssh://[^\\s]+") String repoUrl,
            @Size(max = 255) String targetBranch,
            @Size(max = 255) String primaryTechStack,
            @Min(0) Integer totalCommitCount,
            @Min(0) Long latestCommitTimestamp
    )
    {
    }

    public record PublisherRequest(
            @Size(max = 255) String name,
            @Size(max = 255) String venue )
    {
    }

    public record PublisherResponse( String name, String venue )
    {
    }

    public record ManuscriptRequest(
            @NotBlank @Size(max = 255) String title,
            @JsonProperty("abstract") @Size(max = 10000) String abstractText,
            @Size(max = 100) List<@Size(max = 255) String> authors,
            @Size(max = 100) List<@Size(max = 255) String> keywords,
            @Min(0) @Max(3000) Integer year,
            @Valid PublisherRequest publisher
    )
    {
    }

    public record VideoRequest(
            @Pattern(regexp = "https?://[^\\s]+") String videoUrl,
            @Pattern(regexp = "https?://[^\\s]+") String thumbnailUrl,
            @Min(0) Long durationMillis,
            @Size(max = 5000) String description
    )
    {
    }

    public record FileMetadataResponse(
            String sha256,
            String originalFilename,
            String mediaType
    )
    {
    }

    public record GitRepositoryResponse(
            UUID id,
            UUID projectId,
            String artifactType,
            String repoUrl,
            String targetBranch,
            String primaryTechStack,
            Integer totalCommitCount,
            Long latestCommitTimestamp
    ) implements ArtifactResponse
    {
    }

    public record ManuscriptResponse(
            UUID id,
            UUID projectId,
            String artifactType,
            String title,
            @JsonProperty("abstract") String abstractText,
            List<String> authors,
            List<String> keywords,
            Integer year,
            PublisherResponse publisher,
            FileMetadataResponse file
    ) implements ArtifactResponse
    {
    }

    public record VideoResponse(
            UUID id,
            UUID projectId,
            String artifactType,
            String videoUrl,
            String thumbnailUrl,
            Long durationMillis,
            String description
    ) implements ArtifactResponse
    {
    }
}
