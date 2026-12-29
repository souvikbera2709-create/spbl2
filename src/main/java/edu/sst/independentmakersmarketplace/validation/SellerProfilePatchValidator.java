package edu.sst.independentmakersmarketplace.validation;

import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;
import java.util.regex.Pattern;

public class SellerProfilePatchValidator
        implements ConstraintValidator<ValidSellerProfilePatch, SellerProfilePatchRequest> {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    @Override
    public boolean isValid(SellerProfilePatchRequest value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        boolean valid = true;
        context.disableDefaultConstraintViolation();

        if (value.hasShopName()) {
            valid &= validateRequiredTrimmed(value.getShopName(), "shopName", 2, 100, context);
        }
        if (value.hasEmail()) {
            String email = value.getEmail();
            if (email == null) {
                addViolation(context, "email", "email must not be null");
                valid = false;
            } else {
                String trimmed = email.trim();
                if (trimmed.isEmpty()) {
                    addViolation(context, "email", "email must not be blank");
                    valid = false;
                } else if (trimmed.length() > 254) {
                    addViolation(context, "email", "email must be at most 254 characters");
                    valid = false;
                } else if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
                    addViolation(context, "email", "email must be a valid email address");
                    valid = false;
                }
            }
        }
        if (value.hasDescription()) {
            valid &= validateRequiredTrimmed(value.getDescription(), "description", 5, 1000, context);
        }
        if (value.hasCategories()) {
            valid &= validateTags(value.getCategories(), "categories", "category", context);
        }

        return valid;
    }

    static boolean validateRequiredTrimmed(String raw, String field, int min, int max,
                                           ConstraintValidatorContext context) {
        if (raw == null) {
            addViolation(context, field, field + " must not be null");
            return false;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            addViolation(context, field, field + " must not be blank");
            return false;
        }
        if (trimmed.length() < min || trimmed.length() > max) {
            addViolation(context, field, field + " must be between " + min + " and " + max + " characters after trimming");
            return false;
        }
        return true;
    }

    static boolean validateTags(List<String> tags, String listField, String itemLabel,
                                ConstraintValidatorContext context) {
        if (tags == null) {
            addViolation(context, listField, listField + " must not be null");
            return false;
        }
        boolean valid = true;
        if (tags.size() > 10) {
            addViolation(context, listField, listField + " must contain between 0 and 10 entries");
            valid = false;
        }
        for (int i = 0; i < tags.size(); i++) {
            String tag = tags.get(i);
            String node = listField + "[" + i + "]";
            if (tag == null || tag.trim().isEmpty()) {
                addViolation(context, node, itemLabel + " must not be blank");
                valid = false;
            } else if (tag.trim().length() > 40) {
                addViolation(context, node, itemLabel + " must be between 1 and 40 characters after trimming");
                valid = false;
            }
        }
        return valid;
    }

    static void addViolation(ConstraintValidatorContext context, String field, String message) {
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(field)
                .addConstraintViolation();
    }
}
