package it.bitrule.stray.common.utils.concurrency;

import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

public interface ObjectCache<K, V> {

    @NonNull Optional<V> findById(@Nullable K key);

    @NonNull Optional<V> find(@NonNull Predicate<V> filter);

    @Nullable V remove(@NonNull K key);

    @Nullable V add(@NonNull K key, @NonNull V value);

    boolean contains(@Nullable K key);

    @NonNull Set<K> keys();

    @NonNull Set<V> values();

    @NonNull Map<K, V> toMap();

    int size();

    void clear();
}