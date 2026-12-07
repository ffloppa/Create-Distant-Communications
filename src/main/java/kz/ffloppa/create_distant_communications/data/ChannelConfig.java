package kz.ffloppa.create_distant_communications.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public record ChannelConfig(int keyCode, String label, ResourceLocation freq1, ResourceLocation freq2) {
    public static final int DEFAULT_SLOT_COUNT = 6;
    public static final int MAX_SLOT_COUNT = 8;

    public static final int KEY_W = 87;
    public static final int KEY_S = 83;
    public static final int KEY_A = 65;
    public static final int KEY_D = 68;
    public static final int KEY_SPACE = 32;
    public static final int KEY_LEFT_SHIFT = 340;
    public static final int KEY_Q = 81;
    public static final int KEY_E = 69;

    private static final int[] DEFAULT_KEYS = new int[]{
            KEY_W, KEY_S, KEY_A, KEY_D, KEY_SPACE, KEY_LEFT_SHIFT, KEY_Q, KEY_E
    };

    public static List<ChannelConfig> defaults() {
        return defaultsForCount(DEFAULT_SLOT_COUNT);
    }

    public static List<ChannelConfig> defaultsForCount(int count) {
        ResourceLocation redstone = ResourceLocation.withDefaultNamespace("redstone");
        List<ChannelConfig> all = new ArrayList<>(MAX_SLOT_COUNT);
        all.add(new ChannelConfig(KEY_W, "W", ResourceLocation.withDefaultNamespace("iron_ingot"), redstone));
        all.add(new ChannelConfig(KEY_S, "S", ResourceLocation.withDefaultNamespace("gold_ingot"), redstone));
        all.add(new ChannelConfig(KEY_A, "A", ResourceLocation.withDefaultNamespace("copper_ingot"), redstone));
        all.add(new ChannelConfig(KEY_D, "D", ResourceLocation.withDefaultNamespace("coal"), redstone));
        all.add(new ChannelConfig(KEY_SPACE, "SPACE", ResourceLocation.withDefaultNamespace("emerald"), redstone));
        all.add(new ChannelConfig(KEY_LEFT_SHIFT, "SHIFT", ResourceLocation.withDefaultNamespace("diamond"), redstone));
        all.add(new ChannelConfig(KEY_Q, "Q", ResourceLocation.withDefaultNamespace("lapis_lazuli"), redstone));
        all.add(new ChannelConfig(KEY_E, "E", ResourceLocation.withDefaultNamespace("amethyst_shard"), redstone));

        int clamped = Math.max(1, Math.min(all.size(), count));
        return new ArrayList<>(all.subList(0, clamped));
    }

    public static List<ChannelConfig> normalizeToCount(List<ChannelConfig> source, int targetCount) {
        List<ChannelConfig> defaults = defaultsForCount(targetCount);
        if (source == null || source.isEmpty()) {
            return defaults;
        }
        List<ChannelConfig> result = new ArrayList<>(targetCount);
        for (int i = 0; i < targetCount; i++) {
            if (i < source.size()) {
                result.add(source.get(i));
            } else {
                result.add(defaults.get(i));
            }
        }
        return result;
    }

    public static byte[] encodeList(List<ChannelConfig> configs) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(baos)) {
            out.writeShort(configs.size());
            for (ChannelConfig cfg : configs) {
                out.writeInt(cfg.keyCode());
                out.writeUTF(cfg.label());
                out.writeUTF(cfg.freq1().toString());
                out.writeUTF(cfg.freq2().toString());
            }
        } catch (IOException ignored) {
        }
        return baos.toByteArray();
    }

    public static List<ChannelConfig> decodeList(byte[] bytes) {
        if (bytes == null || bytes.length < 2) {
            return defaults();
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            int count = in.readUnsignedShort();
            if (count <= 0 || count > 32) {
                return defaults();
            }
            List<ChannelConfig> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                int keyCode = in.readInt();
                String label = in.readUTF();
                ResourceLocation f1 = ResourceLocation.tryParse(in.readUTF());
                ResourceLocation f2 = ResourceLocation.tryParse(in.readUTF());
                if (f1 == null) f1 = ResourceLocation.withDefaultNamespace("air");
                if (f2 == null) f2 = ResourceLocation.withDefaultNamespace("air");
                list.add(new ChannelConfig(keyCode, label, f1, f2));
            }
            return list;
        } catch (IOException e) {
            return defaults();
        }
    }

    public static void writeNbt(CompoundTag tag, String key, List<ChannelConfig> configs) {
        ListTag listTag = new ListTag();
        for (ChannelConfig cfg : configs) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("KeyCode", cfg.keyCode());
            entry.putString("Label", cfg.label());
            entry.putString("Freq1", cfg.freq1().toString());
            entry.putString("Freq2", cfg.freq2().toString());
            listTag.add(entry);
        }
        tag.put(key, listTag);
    }

    public static List<ChannelConfig> readNbt(CompoundTag tag, String key, int expectedCount) {
        if (!tag.contains(key, Tag.TAG_LIST)) {
            return defaultsForCount(expectedCount);
        }
        ListTag listTag = tag.getList(key, Tag.TAG_COMPOUND);
        if (listTag.isEmpty()) {
            return defaultsForCount(expectedCount);
        }
        List<ChannelConfig> list = new ArrayList<>(listTag.size());
        for (int i = 0; i < listTag.size(); i++) {
            CompoundTag entry = listTag.getCompound(i);
            int fallbackKey = i < DEFAULT_KEYS.length ? DEFAULT_KEYS[i] : KEY_W;
            int keyCode = entry.contains("KeyCode") ? entry.getInt("KeyCode") : fallbackKey;
            String label = entry.getString("Label");
            ResourceLocation f1 = ResourceLocation.tryParse(entry.getString("Freq1"));
            ResourceLocation f2 = ResourceLocation.tryParse(entry.getString("Freq2"));
            if (f1 == null) f1 = ResourceLocation.withDefaultNamespace("air");
            if (f2 == null) f2 = ResourceLocation.withDefaultNamespace("air");
            list.add(new ChannelConfig(keyCode, label, f1, f2));
        }
        return normalizeToCount(list, expectedCount);
    }
}
