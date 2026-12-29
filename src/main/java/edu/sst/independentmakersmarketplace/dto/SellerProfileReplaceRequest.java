package edu.sst.independentmakersmarketplace.dto;

import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request body for replacing the full editable state of a seller profile ({@code PUT /api/profiles/{id}}).
 */
public record SellerProfileReplaceRequest(
        @NotBlank(message = "shopName must not be blank")
        @TrimmedSize(min = 2, max = 100, message = "shopName must be between 2 and 100 characters after trimming")
        String shopName,

        @NotBlank(message = "email must not be blank")
        @TrimmedSize(max = 254, message = "email must be at most 254 characters")
        @Email(regexp = "^\\s*[^\\s@]+@[^\\s@]+\\.[^\\s@]+\\s*$", message = "email must be a valid email address")
        String email,

        @NotBlank(message = "description must not be blank")
        @TrimmedSize(min = 5, max = 1000, message = "description must be between 5 and 1000 characters after trimming")
        String description,

        @NotNull(message = "categories is required")
        @Size(max = 10, message = "categories must contain between 0 and 10 entries")
        List<
                @NotBlank(message = "category must not be blank")
                @TrimmedSize(min = 1, max = 40, message = "category must be between 1 and 40 characters after trimming")
                String
        > categories
) {
}
