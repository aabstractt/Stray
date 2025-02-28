package it.bitrule.stray.server.utils;

import cn.nukkit.item.Item;
import cn.nukkit.nbt.tag.*;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class ItemUtils {

    private ItemUtils() {
        throw new UnsupportedOperationException("This class cannot be instantiated");
    }

    /**
     * Get the NBT string from the item
     * @param item the item
     * @param key the key
     * @return the string
     */
    public static @Nullable String getNbtString(@Nullable Item item, String key) {
        if (item == null || item.isNull()) return null;

        CompoundTag compoundTag = item.getNamedTag();
        if (compoundTag == null) return null;

        Tag mainTag = compoundTag.get("chorpi");
        if (!(mainTag instanceof CompoundTag)) return null;

        Tag tag = ((CompoundTag) mainTag).get(key);
        return tag instanceof StringTag ? ((StringTag) tag).data : null;
    }

    /**
     * Set the NBT string to the item
     * @param item the item
     * @param key the key
     * @param value the value
     */
    public static void setNbtString(@Nullable Item item, String key, String value) {
        if (item == null || item.isNull()) return;

        CompoundTag compoundTag = item.getOrCreateNamedTag();
        CompoundTag mainTag = compoundTag.getCompound("chorpi");
        if (mainTag == null) mainTag = new CompoundTag("chorpi");

        mainTag.put(key, new StringTag(key, value));
        compoundTag.putCompound("chorpi", mainTag);

        item.setNamedTag(compoundTag);
    }

    /**
     * Get the NBT int from the item
     * @param item the item
     * @param key the key
     * @return the int
     */
    public static int getNbtInt(@Nullable Item item, String key) {
        if (item == null || item.isNull()) return -1;

        CompoundTag compoundTag = item.getNamedTag();
        if (compoundTag == null) return -1;

        Tag mainTag = compoundTag.get("chorpi");
        if (!(mainTag instanceof CompoundTag)) return -1;

        Tag tag = ((CompoundTag) mainTag).get(key);
        return tag instanceof IntTag ? ((IntTag) tag).data : -1;
    }

    /**
     * Set the NBT int to the item
     * @param item the item
     * @param key the key
     * @param value the value
     */
    public static void setNbtInt(@Nullable Item item, String key, int value) {
        if (item == null || item.isNull()) return;

        CompoundTag compoundTag = item.getOrCreateNamedTag();
        CompoundTag mainTag = compoundTag.getCompound("chorpi");
        if (mainTag == null) mainTag = new CompoundTag("chorpi");

        mainTag.put(key, new IntTag(key, value));
        compoundTag.putCompound("chorpi", mainTag);

        item.setNamedTag(compoundTag);
    }

    /**
     * Get the NBT string list from the item
     * @param item the item
     * @param key the key
     * @return the string list
     */
    public static @Nullable List<String> getNbtStringList(@Nullable Item item, String key) {
        if (item == null || item.isNull()) return null;

        CompoundTag compoundTag = item.getNamedTag();
        if (compoundTag == null) return null;

        Tag mainTag = compoundTag.get("chorpi");
        if (!(mainTag instanceof CompoundTag)) return null;

        Tag tag = ((CompoundTag) mainTag).get(key);
        if (!(tag instanceof ListTag<?>)) return null;

        return ((ListTag<?>) tag).getAll().stream()
                .filter(value -> value instanceof StringTag)
                .map(value -> ((StringTag) value).data)
                .toList();
    }

    /**
     * Set the NBT string list to the item
     * @param item the item
     * @param key the key
     * @param value the value
     */
    public static void setNbtStringList(@Nullable Item item, String key, @NonNull List<String> value) {
        if (item == null || item.isNull()) return;

        CompoundTag compoundTag = item.getOrCreateNamedTag();
        CompoundTag mainTag = compoundTag.getCompound("chorpi");
        if (mainTag == null) mainTag = new CompoundTag("chorpi");

        mainTag.put(key, new ListTag<>(key, value.stream().map(v -> new StringTag(v, v)).toList()));
        compoundTag.putCompound("chorpi", mainTag);

        item.setNamedTag(compoundTag);
    }
}