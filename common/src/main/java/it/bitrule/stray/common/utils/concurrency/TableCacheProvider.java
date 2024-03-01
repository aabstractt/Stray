package it.bitrule.stray.common.utils.concurrency;

import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;

public final class TableCacheProvider<P, K, V> {

    private final @NonNull Map<P, Map<K, V>> map = new ConcurrentHashMap<>();

    public @Nullable Map<K, V> row(@NonNull P key) {
        return this.map.get(key);
    }

    public @Nullable Collection<V> rowValues(@NonNull P key) {
        Map<K, V> map = this.map.get(key);
        if (map == null) return null;

        return map.values();
    }

    public @Nullable V value(@NonNull P row, @NonNull K key) {
        Map<K, V> map = this.map.get(row);
        if (map == null) return null;

        return map.get(key);
    }

    public void put(@NonNull P row, @NonNull K key, @NonNull V value) {
        this.map.computeIfAbsent(row, k -> new ConcurrentHashMap<>()).put(key, value);
    }

    public @NonNull V computeIfAbsent(@NonNull P row, @NonNull K key, @NonNull Callable<V> callable) {
        try {
            V output = callable.call();
            this.map.computeIfAbsent(row, k -> new ConcurrentHashMap<>())
                    .put(key, output);

            return output;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public @Nullable V remove(@NonNull P row, @NonNull K key) {
        Map<K, V> map = this.map.get(row);
        if (map == null) return null;

        return map.remove(key);
    }

    public void clear() {
        this.map.clear();
    }

    public void clearRow(@NonNull P row) {
        Map<K, V> map = this.map.get(row);
        if (map == null) return;

        map.clear();
    }
}