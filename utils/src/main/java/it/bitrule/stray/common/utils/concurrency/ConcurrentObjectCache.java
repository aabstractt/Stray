package it.bitrule.stray.common.utils.concurrency;

import lombok.NonNull;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class ConcurrentObjectCache<K, V> implements ObjectCache<K, V> {

    private final @NonNull Map<K, V> localMap = new ConcurrentHashMap<>();

    @Override
    public @NonNull Optional<V> findById(@Nullable K key) {
        return Optional.ofNullable(key != null ? this.localMap.get(key) : null);
    }

    public @NonNull Optional<V> find(@NonNull Predicate<V> filter) {
        return this.localMap.values().stream()
                .filter(filter)
                .findFirst();
    }

    @Override
    public @Nullable V remove(@NonNull K key) {
        return this.localMap.remove(key);
    }

    @Override
    public @Nullable V add(@NotNull K key, @NotNull V value) {
        return this.localMap.put(key, value);
    }

    @Override
    public boolean contains(@Nullable K key) {
        return key != null && this.localMap.containsKey(key);
    }

    @Override
    public @NonNull Set<K> keys() {
        return this.localMap.keySet();
    }

    @Override
    public @NonNull Set<V> values() {
        return new HashSet<>(this.localMap.values());
    }

    @Override
    public @NonNull Map<K, V> toMap() {
        return this.localMap;
    }

    @Override
    public int size() {
        return this.localMap.size();
    }

    @Override
    public void clear() {
        this.localMap.clear();
    }
}