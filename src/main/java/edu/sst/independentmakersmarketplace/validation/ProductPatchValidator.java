package edu.sst.independentmakersmarketplace.validation;

import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ProductPatchValidator
        implements ConstraintValidator<ValidProductPatch, ProductPatchRequest> {

    @Override
    public boolean isValid(ProductPatchRequest value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        boolean valid = true;
        context.disableDefaultConstraintViolation();

        if (value.hasName()) {
            valid &= SellerProfilePatchValidator.validateRequiredTrimmed(
                    value.getName(), "name", 2, 100, context);
        }
        if (value.hasDescription()) {
            valid &= SellerProfilePatchValidator.validateRequiredTrimmed(
                    value.getDescription(), "description", 5, 1000, context);
        }
        if (value.hasTags()) {
            valid &= SellerProfilePatchValidator.validateTags(
                    value.getTags(), "tags", "tag", context);
        }
        if (value.hasOwnerId()) {
            Long ownerId = value.getOwnerId();
            if (ownerId == null) {
                SellerProfilePatchValidator.addViolation(context, "ownerId", "ownerId must not be null");
                valid = false;
            } else if (ownerId <= 0) {
                SellerProfilePatchValidator.addViolation(context, "ownerId", "ownerId must be a positive integer");
                valid = false;
            }
        }

        return valid;
    }
}
