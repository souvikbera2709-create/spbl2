package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * Paginated response DTO for product listing collection endpoints.
 */
public record ProductPageResponse(
        List<ProductResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
