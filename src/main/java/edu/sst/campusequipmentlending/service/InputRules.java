package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Service-side normalization and defensive validation. Controllers validate DTOs first with Bean
 * Validation; these checks catch anything that still reaches the service (for example NUL
 * characters PostgreSQL cannot store, or direct service calls) and raise
 * {@link InvalidRequestException} before any data is changed.
 */
final class InputRules {

    static final int NAME_MIN = 2;
    static final int NAME_MAX = 100;
    static final int SUMMARY_MIN = 5;
    static final int SUMMARY_MAX = 1000;
    static final int EMAIL_MAX = 254;
    static final int TAG_MIN = 1;
    static final int TAG_MAX = 40;
    static final int MAX_TAGS = 10;

    private static final Pattern SIMPLE_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+$");

    private InputRules() {
    }

    static String requireText(String value, String field, int min, int max) {
        if (value == null) {
            throw new InvalidRequestException(field, "is required");
        }
        if (value.indexOf('\0') >= 0) {
            throw new InvalidRequestException(field, "must not contain a NUL character");
        }
        if (isBlankOrControlOnly(value)) {
            throw new InvalidRequestException(field, "must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new InvalidRequestException(field,
                    "must be between " + min + " and " + max + " characters after trimming");
        }
        return trimmed;
    }

    static String requireName(String value, String field) {
        return requireText(value, field, NAME_MIN, NAME_MAX);
    }

    static String requireSummary(String value, String field) {
        return requireText(value, field, SUMMARY_MIN, SUMMARY_MAX);
    }

    static String normalizeEmail(String email) {
        String trimmed = requireText(email, "email", 1, EMAIL_MAX);
        if (!SIMPLE_EMAIL.matcher(trimmed).matches()) {
            throw new InvalidRequestException("email", "must be a valid email address");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    static Set<String> normalizeCategories(Collection<String> rawCategories) {
        if (rawCategories == null) {
            throw new InvalidRequestException("categories", "is required");
        }
        if (rawCategories.size() > MAX_TAGS) {
            throw new InvalidRequestException("categories", "must contain at most " + MAX_TAGS + " tags");
        }
        Set<String> normalized = new HashSet<>();
        for (String raw : rawCategories) {
            normalized.add(requireText(raw, "categories", TAG_MIN, TAG_MAX).toLowerCase(Locale.ROOT));
        }
        return normalized;
    }

    static List<String> sortCategories(Set<String> categories) {
        return categories.stream().sorted().toList();
    }

    static String requireSearchTag(String tag) {
        return requireText(tag, "tag", TAG_MIN, TAG_MAX);
    }

    static Long requirePositiveId(Long id, String field) {
        if (id == null) {
            throw new InvalidRequestException(field, "is required");
        }
        if (id <= 0) {
            throw new InvalidRequestException(field, "must be a positive integer");
        }
        return id;
    }

    private static boolean isBlankOrControlOnly(String value) {
        return value.isBlank()
                || value.chars().allMatch(ch -> Character.isWhitespace(ch) || Character.isISOControl(ch));
    }
}
