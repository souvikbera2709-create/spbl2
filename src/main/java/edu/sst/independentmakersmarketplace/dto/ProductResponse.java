package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * API representation of a product listing returned on reads and writes.
 */
public record ProductResponse(
        Long id,
        String name,
        String description,
        List<String> tags,
        Long ownerId
) {
}
