package com.bookit.Api.services.dto.pagination;

import java.util.List;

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
@Schema(description = "Paginated response wrapper")
public class PagedResponse<T> {
    @JsonProperty("data")
    @Schema(description = "Array of data items")
    private List<T> data;

    @JsonProperty("meta")
    @Schema(description = "Pagination metadata")
    private PaginationMeta meta;
}
