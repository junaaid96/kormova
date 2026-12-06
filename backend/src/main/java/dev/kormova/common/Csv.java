package dev.kormova.common;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

/** Skills and perks are stored as comma-separated text; this keeps the (de)serialisation in one place. */
public final class Csv {
    private Csv() {
    }

    public static List<String> split(String value) {
        if (value == null || value.isBlank()) return List.of();
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new))
                .stream().toList();
    }

    public static String join(Collection<String> values) {
        if (values == null) return "";
        return String.join(", ", values.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty())
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new)));
    }
}
