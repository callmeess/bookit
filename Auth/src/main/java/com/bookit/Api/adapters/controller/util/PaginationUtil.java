package com.bookit.Api.adapters.controller.util;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.bookit.Api.services.dto.pagination.PagedResponse;
import com.bookit.Api.services.dto.pagination.PaginationLinks;
import com.bookit.Api.services.dto.pagination.PaginationMeta;

import jakarta.servlet.http.HttpServletRequest;

public final class PaginationUtil {

    private PaginationUtil() {
    }

    public static <T> PagedResponse<T> createPagedResponse(Page<T> page, HttpServletRequest request) {
        String basePath = getBasePath(request);
        return createPagedResponse(
                page.getContent(),
                page.getNumber() + 1, // Convert 0-based to 1-based
                page.getSize(),
                page.getTotalElements(),
                basePath);
    }

    /**
     * Create a paginated response from a list of data.
     *
     * @param data        List of data elements
     * @param currentPage Current page number (1-based)
     * @param perPage     Number of items per page
     * @param total       Total number of items
     * @param basePath    Base URL path for pagination links
     * @param <T>         Type of the data elements
     * @return PagedResponse with data and pagination metadata
     */
    public static <T> PagedResponse<T> createPagedResponse(
            List<T> data,
            int currentPage,
            int perPage,
            long total,
            String basePath) {

        int lastPage = (int) Math.ceil((double) total / perPage);

        Integer from = null;
        Integer to = null;
        if (!data.isEmpty()) {
            from = (currentPage - 1) * perPage + 1;
            to = Math.min(from + data.size() - 1, (int) total);
        }

        // Build pagination links
        PaginationLinks links = buildPaginationLinks(basePath, currentPage, lastPage);

        // Build pagination metadata
        PaginationMeta meta = new PaginationMeta(
                currentPage,
                from,
                to,
                lastPage,
                basePath,
                links,
                perPage,
                total);

        return new PagedResponse<>(data, meta);
    }

    /**
     * Build pagination navigation links.
     *
     * @param basePath    Base URL path
     * @param currentPage Current page number
     * @param lastPage    Last page number
     * @return PaginationLinks object with first, last, prev, next links
     */
    private static PaginationLinks buildPaginationLinks(String basePath, int currentPage, int lastPage) {
        String first = buildPageUrl(basePath, 1);
        String last = buildPageUrl(basePath, lastPage);
        String prev = currentPage > 1 ? buildPageUrl(basePath, currentPage - 1) : null;
        String next = currentPage < lastPage ? buildPageUrl(basePath, currentPage + 1) : null;

        return new PaginationLinks(first, last, prev, next);
    }

    /**
     * Build a URL for a specific page.
     *
     * @param basePath Base URL path
     * @param page     Page number
     * @return Complete URL with page parameter
     */
    private static String buildPageUrl(String basePath, int page) {
        if (basePath.contains("?")) {
            return basePath + "&page=" + page;
        }
        return basePath + "?page=" + page;
    }

    /**
     * Extract the base path from the current request.
     *
     * @param request HttpServletRequest
     * @return Base path including query parameters (excluding page parameter)
     */
    private static String getBasePath(HttpServletRequest request) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        String requestUri = request.getRequestURI();
        String queryString = request.getQueryString();

        StringBuilder basePath = new StringBuilder(baseUrl).append(requestUri);

        if (queryString != null && !queryString.isEmpty()) {
            // Remove existing page parameter if present
            String cleanedQuery = queryString.replaceAll("&?page=\\d+", "").replaceAll("^&", "");
            if (!cleanedQuery.isEmpty()) {
                basePath.append("?").append(cleanedQuery);
            }
        }

        return basePath.toString();
    }

    /**
     * Create a paginated response with default page size.
     *
     * @param data        List of data elements
     * @param currentPage Current page number (1-based)
     * @param total       Total number of items
     * @param basePath    Base URL path for pagination links
     * @param <T>         Type of the data elements
     * @return PagedResponse with data and pagination metadata
     */
    public static <T> PagedResponse<T> createPagedResponse(
            List<T> data,
            int currentPage,
            long total,
            String basePath) {
        return createPagedResponse(data, currentPage, 10, total, basePath);
    }
}
