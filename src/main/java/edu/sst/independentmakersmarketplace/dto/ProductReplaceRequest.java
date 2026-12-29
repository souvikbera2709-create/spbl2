package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * Request body for replacing the full editable state of a product listing ({@code PUT /api/listings/{id}}).
 */
public record ProductReplaceRequest(
        String name,
        String description,
        List<String> tags,
        Long ownerId
) {
}
