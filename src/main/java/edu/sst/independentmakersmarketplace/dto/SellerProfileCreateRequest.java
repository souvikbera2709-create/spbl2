package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * Request body for creating a new seller profile ({@code POST /api/profiles}).
 */
public record SellerProfileCreateRequest(
        String shopName,
        String email,
        String description,
        List<String> categories
) {
}
