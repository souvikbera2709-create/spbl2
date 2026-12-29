package edu.sst.independentmakersmarketplace.dto;

import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request body for replacing the full editable state of a product listing ({@code PUT /api/listings/{id}}).
 */
public record ProductReplaceRequest(
        @NotBlank(message = "name must not be blank")
        @TrimmedSize(min = 2, max = 100, message = "name must be between 2 and 100 characters after trimming")
        String name,

        @NotBlank(message = "description must not be blank")
        @TrimmedSize(min = 5, max = 1000, message = "description must be between 5 and 1000 characters after trimming")
        String description,

        @NotNull(message = "tags is required")
        @Size(max = 10, message = "tags must contain between 0 and 10 entries")
        List<
                @NotBlank(message = "tag must not be blank")
                @TrimmedSize(min = 1, max = 40, message = "tag must be between 1 and 40 characters after trimming")
                String
        > tags,

        @NotNull(message = "ownerId is required")
        @Positive(message = "ownerId must be a positive integer")
        Long ownerId
) {
}
