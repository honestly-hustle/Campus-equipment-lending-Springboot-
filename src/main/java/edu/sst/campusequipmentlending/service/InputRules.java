package edu.sst.campusequipmentlending.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Shared normalization and boundary validation rules for text fields, emails, and category tags.
 */
final class InputRules {

    private InputRules() {
    }

    static String requireCleanText(String value, String fieldName) {
        if (value == null) {
            throw badRequest(fieldName + " must not be null");
        }
        if (value.indexOf('\0') >= 0) {
            throw badRequest(fieldName + " must not contain a NUL character");
        }
        if (isBlankOrControlOnly(value)) {
            throw badRequest(fieldName + " must not be blank");
        }
        return value.trim();
    }

    static String normalizeEmail(String email) {
        return requireCleanText(email, "email").toLowerCase(Locale.ROOT);
    }

    static Set<String> normalizeCategories(Collection<String> rawCategories) {
        if (rawCategories == null || rawCategories.isEmpty()) {
            throw badRequest("categories must contain at least one category");
        }
        Set<String> normalized = new HashSet<>();
        for (String raw : rawCategories) {
            normalized.add(requireCleanText(raw, "category").toLowerCase(Locale.ROOT));
        }
        return normalized;
    }

    static List<String> sortCategories(Set<String> categories) {
        return categories.stream().sorted().toList();
    }

    static String requireSearchTag(String tag) {
        return requireCleanText(tag, "tag");
    }

    private static boolean isBlankOrControlOnly(String value) {
        return value.isBlank()
                || value.chars().allMatch(ch -> Character.isWhitespace(ch) || Character.isISOControl(ch));
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
