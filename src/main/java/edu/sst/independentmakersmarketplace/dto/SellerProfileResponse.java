package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * API representation of a seller profile returned on reads and writes.
 */
public record SellerProfileResponse(
        Long id,
        String shopName,
        String email,
        String description,
        List<String> categories
) {
}
