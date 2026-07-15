package com.bookit.Api.adapters.controller.util.filter;

import org.springframework.data.domain.Sort;

public final class OrderParser {

    private OrderParser() {
        // Utility class - prevent instantiation
    }

    /**
     * Parse order string and create Spring Data Sort object.
     *
     * @param orderSpec    Order specification in format "fieldName:direction" or
     *                     just "fieldName"
     * @param defaultField Default field to sort by if parsing fails
     * @return Sort object
     */
    public static Sort parseOrder(String orderSpec, String defaultField) {
        if (orderSpec == null || orderSpec.trim().isEmpty()) {
            return Sort.by(Sort.Direction.DESC, defaultField);
        }

        String[] parts = orderSpec.split(":");
        String field = parts[0].trim();

        if (field.isEmpty()) {
            return Sort.by(Sort.Direction.DESC, defaultField);
        }

        Sort.Direction direction = Sort.Direction.ASC; // Default to ASC

        if (parts.length > 1) {
            String directionStr = parts[1].trim().toLowerCase();
            if ("desc".equals(directionStr)) {
                direction = Sort.Direction.DESC;
            }
        }

        return Sort.by(direction, field);
    }

    /**
     * Parse order string with default direction.
     *
     * @param orderSpec        Order specification
     * @param defaultField     Default field to sort by
     * @param defaultDirection Default sort direction
     * @return Sort object
     */
    public static Sort parseOrder(String orderSpec, String defaultField, Sort.Direction defaultDirection) {
        if (orderSpec == null || orderSpec.trim().isEmpty()) {
            return Sort.by(defaultDirection, defaultField);
        }

        String[] parts = orderSpec.split(":");
        String field = parts[0].trim();

        if (field.isEmpty()) {
            return Sort.by(defaultDirection, defaultField);
        }

        Sort.Direction direction = Sort.Direction.ASC; // Default to ASC when field is provided

        if (parts.length > 1) {
            String directionStr = parts[1].trim().toLowerCase();
            if ("desc".equals(directionStr)) {
                direction = Sort.Direction.DESC;
            }
        }

        return Sort.by(direction, field);
    }
}
