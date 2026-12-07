package kz.ffloppa.create_distant_communications.data;

import kz.ffloppa.create_distant_communications.utils.DataRecieveType;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.ByteBuffer;

public class PingData implements DataType {
    private final BlockPos broadcasterPos;
    private final int channel;
    private final float rainLevel;
    private final float thunderLevel;
    private final long timestamp;

    public PingData(BlockPos broadcasterPos, int channel, float rainLevel, float thunderLevel, long timestamp) {
        this.broadcasterPos = broadcasterPos;
        this.channel = channel;
        this.rainLevel = rainLevel;
        this.thunderLevel = thunderLevel;
        this.timestamp = timestamp;
    }

    public BlockPos getBroadcasterPos() {
        return broadcasterPos;
    }

    public int getChannel() {
        return channel;
    }

    public float getRainLevel() {
        return rainLevel;
    }

    public float getThunderLevel() {
        return thunderLevel;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public @NotNull DataRecieveType getType() {
        return DataRecieveType.PING;
    }

    @Override
    public byte[] getBytes() {
        return toBytes();
    }

    @Override
    public int getSize() {
        return 32;
    }

    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(32);
        buf.putInt(broadcasterPos.getX());
        buf.putInt(broadcasterPos.getY());
        buf.putInt(broadcasterPos.getZ());
        buf.putInt(channel);
        buf.putFloat(rainLevel);
        buf.putFloat(thunderLevel);
        buf.putLong(timestamp);
        return buf.array();
    }

    @Nullable
    public static PingData fromBytes(byte[] raw) {
        if (raw == null || raw.length < 32) {
            return null;
        }
        ByteBuffer buf = ByteBuffer.wrap(raw);
        BlockPos pos = new BlockPos(buf.getInt(), buf.getInt(), buf.getInt());
        int channel = buf.getInt();
        float rain = buf.getFloat();
        float thunder = buf.getFloat();
        long ts = buf.getLong();
        return new PingData(pos, channel, rain, thunder, ts);
    }
}
