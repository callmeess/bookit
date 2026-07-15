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
@Schema(description = "Pagination metadata")
public class PaginationMeta {
    @JsonProperty("current_page")
    @Schema(description = "Current page number", example = "1")
    private int currentPage;

    @JsonProperty("from")
    @Schema(description = "Starting item number", example = "1")
    private Integer from;

    @JsonProperty("to")
    @Schema(description = "Ending item number", example = "10")
    private Integer to;

    @JsonProperty("last_page")
    @Schema(description = "Last page number", example = "3")
    private int lastPage;

    @JsonProperty("path")
    @Schema(description = "API endpoint path", example = "/api/projects")
    private String path;

    @JsonProperty("links")
    @Schema(description = "Pagination navigation links")
    private PaginationLinks links;

    @JsonProperty("per_page")
    @Schema(description = "Items per page", example = "10")
    private int perPage;

    @JsonProperty("total")
    @Schema(description = "Total number of items", example = "25")
    private long total;
}
