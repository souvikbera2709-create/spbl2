package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * Request body for creating a new product listing ({@code POST /api/listings}).
 */
public record ProductCreateRequest(
        String name,
        String description,
        List<String> tags,
        Long ownerId
) {
}
