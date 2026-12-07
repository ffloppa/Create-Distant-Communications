package kz.ffloppa.create_distant_communications.data;

import kz.ffloppa.create_distant_communications.AnalogVideo;
import kz.ffloppa.create_distant_communications.utils.DataRecieveType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.ByteBuffer;

public class VideoStripData implements DataType {
    public static final int HEADER_SIZE = 12;
    public static final int FOOTER_SIZE = 2;

    private final int frameId;
    private final int stripIndex;
    private final int totalStrips;
    private final byte[] pixels;

    public VideoStripData(int frameId, int stripIndex, int totalStrips, byte[] pixels) {
        this.frameId = frameId;
        this.stripIndex = stripIndex;
        this.totalStrips = totalStrips;
        this.pixels = pixels != null ? pixels : new byte[0];
    }

    public int getFrameId() {
        return frameId;
    }

    public int getStripIndex() {
        return stripIndex;
    }

    public int getTotalStrips() {
        return totalStrips;
    }

    public byte[] getPixels() {
        return pixels;
    }

    @Override
    public @NotNull DataRecieveType getType() {
        return DataRecieveType.VIDEO_STRIP;
    }

    @Override
    public byte[] getBytes() {
        return toBytes();
    }

    @Override
    public int getSize() {
        return HEADER_SIZE + pixels.length + FOOTER_SIZE;
    }

    public byte[] toBytes() {
        int payloadLen = HEADER_SIZE + pixels.length;
        ByteBuffer buf = ByteBuffer.allocate(payloadLen + FOOTER_SIZE);
        buf.putInt(frameId);
        buf.putShort((short) stripIndex);
        buf.putShort((short) totalStrips);
        buf.putInt(pixels.length);
        buf.put(pixels);
        byte[] arr = buf.array();
        int crc = AnalogVideo.computeCrc16(arr, 0, payloadLen);
        buf.putShort((short) crc);
        return arr;
    }

    @Nullable
    public static VideoStripData fromBytes(byte[] raw) {
        if (raw == null || raw.length < HEADER_SIZE + FOOTER_SIZE) {
            return null;
        }
        ByteBuffer buf = ByteBuffer.wrap(raw);
        int frameId = buf.getInt();
        int stripIndex = buf.getShort() & 0xFFFF;
        int totalStrips = buf.getShort() & 0xFFFF;
        int pixelLen = buf.getInt();
        if (pixelLen < 0 || raw.length < HEADER_SIZE + pixelLen + FOOTER_SIZE) {
            return null;
        }
        byte[] pixels = new byte[pixelLen];
        buf.get(pixels);
        return new VideoStripData(frameId, stripIndex, totalStrips, pixels);
    }
}
