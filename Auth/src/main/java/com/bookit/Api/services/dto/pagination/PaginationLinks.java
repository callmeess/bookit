package com.bookit.Api.services.dto.pagination;

import com.fasterxml.jackson.annotation.JsonProperty;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Pagination navigation links")
public class PaginationLinks {
    @JsonProperty("first")
    @Schema(description = "URL to first page", example = "/api/projects?page=1&perPage=10")
    private String first;

    @JsonProperty("last")
    @Schema(description = "URL to last page", example = "/api/projects?page=3&perPage=10")
    private String last;

    @JsonProperty("prev")
    @Schema(description = "URL to previous page", example = "/api/projects?page=1&perPage=10", nullable = true)
    private String prev;

    @JsonProperty("next")
    @Schema(description = "URL to next page", example = "/api/projects?page=3&perPage=10", nullable = true)
    private String next;
}
