package kz.ffloppa.create_distant_communications.data;

import kz.ffloppa.create_distant_communications.utils.DataRecieveType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class InputData implements DataType {
    public record ChannelCommand(ResourceLocation freq1, ResourceLocation freq2, int strength) {
    }

    private final List<ChannelCommand> commands;

    public InputData(List<ChannelCommand> commands) {
        this.commands = commands != null ? List.copyOf(commands) : Collections.emptyList();
    }

    public List<ChannelCommand> getCommands() {
        return commands;
    }

    @Override
    public @NotNull DataRecieveType getType() {
        return DataRecieveType.INPUT;
    }

    @Override
    public byte[] getBytes() {
        return toBytes();
    }

    @Override
    public int getSize() {
        return toBytes().length;
    }

    public byte[] toBytes() {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(baos)) {
            out.writeShort(commands.size());
            for (ChannelCommand cmd : commands) {
                out.writeUTF(cmd.freq1().toString());
                out.writeUTF(cmd.freq2().toString());
                out.writeByte(Math.max(0, Math.min(15, cmd.strength())));
            }
        } catch (IOException ignored) {
        }
        return baos.toByteArray();
    }

    @Nullable
    public static InputData fromBytes(byte[] raw) {
        if (raw == null || raw.length < 2) {
            return null;
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
            int count = in.readUnsignedShort();
            if (count > 64) {
                return null;
            }
            List<ChannelCommand> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                ResourceLocation f1 = ResourceLocation.tryParse(in.readUTF());
                ResourceLocation f2 = ResourceLocation.tryParse(in.readUTF());
                int strength = in.readUnsignedByte() & 0x0F;
                if (f1 != null && f2 != null) {
                    list.add(new ChannelCommand(f1, f2, strength));
                }
            }
            return new InputData(list);
        } catch (IOException e) {
            return null;
        }
    }
}
