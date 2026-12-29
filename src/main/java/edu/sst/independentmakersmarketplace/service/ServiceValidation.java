package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Shared service-layer validation and normalization helpers.
 * Mirrors Lab 03 DTO/parameter validation rules for defense-in-depth when services are called directly.
 */
final class ServiceValidation {

    static final int MIN_NAME_LENGTH = 2;
    static final int MAX_NAME_LENGTH = 100;
    static final int MAX_EMAIL_LENGTH = 254;
    static final int MIN_DESCRIPTION_LENGTH = 5;
    static final int MAX_DESCRIPTION_LENGTH = 1000;
    static final int MAX_TAG_COUNT = 10;
    static final int MIN_TAG_LENGTH = 1;
    static final int MAX_TAG_LENGTH = 40;
    static final int MIN_PAGE_SIZE = 1;
    static final int MAX_PAGE_SIZE = 100;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private ServiceValidation() {
    }

    static <T> T requireBody(T body, String message) {
        if (body == null) {
            throw new InvalidRequestException(message);
        }
        return body;
    }

    static Long requirePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException(fieldName + " must be a positive integer");
        }
        return id;
    }

    static String requireText(String value, String fieldName, int minLength, int maxLength) {
        if (value == null) {
            throw new InvalidRequestException(fieldName + " must not be null");
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidRequestException(fieldName + " must not be blank");
        }
        if (trimmed.length() < minLength || trimmed.length() > maxLength) {
            throw new InvalidRequestException(
                    fieldName + " must be between " + minLength + " and " + maxLength + " characters after trimming");
        }
        return trimmed;
    }

    static String requireEmail(String value) {
        if (value == null) {
            throw new InvalidRequestException("email must not be null");
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidRequestException("email must not be blank");
        }
        if (trimmed.length() > MAX_EMAIL_LENGTH) {
            throw new InvalidRequestException("email must be at most " + MAX_EMAIL_LENGTH + " characters");
        }
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new InvalidRequestException("email must be a valid email address");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    static String requireTagQuery(String tag) {
        return requireText(tag, "tag", MIN_TAG_LENGTH, MAX_TAG_LENGTH);
    }

    static Set<String> requireAndNormalizeTags(Collection<String> values, String fieldName) {
        if (values == null) {
            throw new InvalidRequestException(fieldName + " is required");
        }
        if (values.size() > MAX_TAG_COUNT) {
            throw new InvalidRequestException(
                    fieldName + " must contain between 0 and " + MAX_TAG_COUNT + " entries");
        }
        Set<String> normalized = new LinkedHashSet<>();
        Set<String> seenLower = new HashSet<>();
        for (String value : values) {
            String trimmed = requireText(value, fieldName + " entry", MIN_TAG_LENGTH, MAX_TAG_LENGTH);
            if (seenLower.add(trimmed.toLowerCase(Locale.ROOT))) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    static Pageable createPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("page must be greater than or equal to 0");
        }
        if (size < MIN_PAGE_SIZE || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException(
                    "size must be between " + MIN_PAGE_SIZE + " and " + MAX_PAGE_SIZE);
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }
}
