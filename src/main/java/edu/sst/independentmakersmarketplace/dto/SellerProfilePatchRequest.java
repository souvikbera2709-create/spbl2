package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * Request body for partially updating a seller profile ({@code PATCH /api/profiles/{id}}).
 * Both omitted fields and explicit {@code null} values leave the corresponding stored field unchanged.
 */
public record SellerProfilePatchRequest(
        String shopName,
        String email,
        String description,
        List<String> categories
) {
}
