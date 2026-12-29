package edu.sst.independentmakersmarketplace.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Shared input validation and normalization helpers used by Lab 02 services.
 * Can be replaced or complemented by Bean Validation and a global exception handler in later labs.
 */
final class ServiceValidation {

    static final int MAX_NAME_LENGTH = 150;
    static final int MAX_EMAIL_LENGTH = 254;
    static final int MAX_DESCRIPTION_LENGTH = 2000;
    static final int MAX_TAG_LENGTH = 100;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private ServiceValidation() {
    }

    static <T> T requireBody(T body, String message) {
        if (body == null) {
            throw badRequest(message);
        }
        return body;
    }

    static Long requirePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw badRequest(fieldName + " must be a positive number");
        }
        return id;
    }

    static String requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.trim().isEmpty()) {
            throw badRequest(fieldName + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw badRequest(fieldName + " must not exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    static String normalizeOptionalText(String value, String fieldName, int maxLength) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw badRequest(fieldName + " must not exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    static String requireEmail(String value) {
        String trimmed = requireText(value, "email", MAX_EMAIL_LENGTH);
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw badRequest("email must be a valid email address");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    static String requireTagQuery(String tag) {
        return requireText(tag, "tag", MAX_TAG_LENGTH);
    }

    static Set<String> normalizeTags(Collection<String> values, String fieldName) {
        Set<String> normalized = new LinkedHashSet<>();
        if (values == null) {
            return normalized;
        }
        Set<String> seenLower = new HashSet<>();
        for (String value : values) {
            String trimmed = requireText(value, fieldName + " entry", MAX_TAG_LENGTH);
            if (seenLower.add(trimmed.toLowerCase(Locale.ROOT))) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
