package com.codewalnut.search;

import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public record SearchQuery(String q, String category, int page, int size) {
    private static final Set<String> CATEGORIES = Set.of("TOOLS", "OFFICE", "ELECTRONICS");

    public SearchQuery {
        q = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        category = category == null ? "" : category.trim();
        if (q.length() > 80) {
            throw badRequest("q is limited to 80 characters");
        }
        if (page < 0 || page > 1000) {
            throw badRequest("page must be between 0 and 1000");
        }
        if (size < 1 || size > 100) {
            throw badRequest("size must be between 1 and 100");
        }
        if (!category.isEmpty() && !CATEGORIES.contains(category)) {
            throw badRequest("invalid category");
        }
    }

    public String prefixUpperBound() {
        if (q.isEmpty()) return "\uffff";
        for (int i = q.length() - 1; i >= 0; i--) {
            char c = q.charAt(i);
            if (c != Character.MAX_VALUE) {
                return q.substring(0, i) + (char) (c + 1);
            }
        }
        return q + Character.MAX_VALUE;
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
