package com.bookcrossing.backend.common;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import java.util.Locale;

public final class SearchTextNormalizer {

    private SearchTextNormalizer() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.ROOT).replace('ё', 'е');
    }

    public static Expression<String> normalizedLower(CriteriaBuilder cb, Path<String> path) {
        Expression<String> lower = cb.lower(path);
        return cb.function("translate", String.class, lower, cb.literal("ё"), cb.literal("е"));
    }
}
