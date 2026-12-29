package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * Request body for replacing the full editable state of a seller profile ({@code PUT /api/profiles/{id}}).
 */
public record SellerProfileReplaceRequest(
        String shopName,
        String email,
        String description,
        List<String> categories
) {
}
