package com.bookit.Api.adapters.controller.util.filter;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Represents filtering and pagination criteria for queries.
 * This class encapsulates all common query parameters used across endpoints.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FilterCriteria {

    /**
     * Page number (1-based)
     */
    private int page = 1;

    /**
     * Number of items per page
     */
    private int perPage = 10;

    /**
     * Order/sort specification in format "fieldName:direction"
     * Example: "name:asc" or "createdAt:desc"
     * If direction is omitted, defaults to "asc"
     */
    private String order;

    /**
     * Search query string
     */
    private String search;

    /**
     * Get page number adjusted to 0-based indexing for Spring Data
     */
    public int getPageZeroBased() {
        return Math.max(0, page - 1);
    }

    /**
     * Get safe page size (minimum 1, maximum 100)
     */
    public int getSafePerPage() {
        return Math.max(1, Math.min(perPage, 100));
    }

    /**
     * Check if search is active
     */
    public boolean hasSearch() {
        return search != null && !search.trim().isEmpty();
    }

    /**
     * Check if ordering is specified
     */
    public boolean hasOrder() {
        return order != null && !order.trim().isEmpty();
    }
}
