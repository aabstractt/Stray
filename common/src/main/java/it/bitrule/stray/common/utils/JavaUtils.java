package it.bitrule.stray.common.utils;

import lombok.NonNull;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

@UtilityClass
public final class JavaUtils {

    public @Nullable Integer parseNumeric(@NonNull String argument) {
        try {
            return Integer.parseInt(argument);
        } catch (Exception ignored) {
            return null;
        }
    }

    public @Nullable Double parseDouble(@NonNull String argument) {
        try {
            return Double.parseDouble(argument);
        } catch (Exception ignored) {
            return null;
        }
    }

    public static double parseDouble(double value, int decimals) {
        return BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).doubleValue();
    }

    public @NonNull String defaultIfNull(@Nullable String input, @NonNull String def) {
        return input != null ? input : def;
    }

    public @NonNull String capitalize(@NonNull String input) {
        if (input.length() <= 1) return input.toUpperCase();

        return input.substring(0, 1).toUpperCase() + input.substring(1);
    }

    public @NonNull String[] substringsBetween(@NonNull String string, @NonNull String start, @NonNull String end) {
        return StringUtils.substringsBetween(string, start, end);
    }

    public @NonNull <V> Optional<V> findFirst(@NonNull Collection<V> current, @NonNull Predicate<V> predicate) {
        for (V v : current) {
            if (!predicate.test(v)) continue;

            return Optional.ofNullable(v);
        }

        return Optional.empty();
    }

    public @NonNull <V> Set<V> filterSet(@NonNull Collection<V> current, @NonNull Predicate<V> predicate) {
        Set<V> newSet = new HashSet<>();

        for (V v : current) {
            if (!predicate.test(v)) continue;

            newSet.add(v);
        }

        return newSet;
    }

    public <V> int sumSet(@NonNull Collection<V> current, Function<V, Integer> function) {
        int sum = 0;

        for (V v : current) {
            sum += function.apply(v);
        }

        return sum;
    }

    public @NonNull <K, V> Set<V> mapToObject(@NonNull Collection<K> current, @NonNull Function<K, V> function) {
        Set<V> newSet = new HashSet<>();

        for (K k : current) {
            V value = function.apply(k);
            if (value == null) continue;

            newSet.add(value);
        }

        return newSet;
    }
}