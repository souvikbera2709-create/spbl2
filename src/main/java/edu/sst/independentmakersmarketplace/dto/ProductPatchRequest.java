package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * Request body for partially updating a product listing ({@code PATCH /api/listings/{id}}).
 * Both omitted fields and explicit {@code null} values leave the corresponding stored field unchanged.
 */
public record ProductPatchRequest(
        String name,
        String description,
        List<String> tags,
        Long ownerId
) {
}
