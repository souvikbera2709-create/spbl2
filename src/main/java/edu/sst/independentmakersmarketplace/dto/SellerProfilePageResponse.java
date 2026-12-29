package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * Paginated response DTO for seller profile collection endpoints.
 */
public record SellerProfilePageResponse(
        List<SellerProfileResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
