package kz.ffloppa.create_distant_communications;

import java.nio.ByteBuffer;

public final class AnalogVideo {
    public static final int WIDTH = 160;
    public static final int HEIGHT = 120;
    public static final int STRIP_HEIGHT = 6;
    public static final int TOTAL_STRIPS = HEIGHT / STRIP_HEIGHT;
    public static final int STRIP_PIXEL_BYTES = WIDTH * STRIP_HEIGHT * 2;

    private AnalogVideo() {
    }

    /**
     * Encodes one horizontal scanline strip from an OpenGL RGBA ByteBuffer (bottom-to-top Y)
     * into 16-bit RGB565 bytes (top-to-bottom).
     */
    public static byte[] encodeStripRgb565(ByteBuffer rgbaFlipped, int width, int height, int stripIndex, int stripHeight) {
        int startY = stripIndex * stripHeight;
        int rows = Math.min(stripHeight, height - startY);
        if (rows <= 0) {
            return new byte[0];
        }

        byte[] out = new byte[width * rows * 2];
        int outIdx = 0;

        for (int row = 0; row < rows; row++) {
            int y = startY + row;
            int glY = height - 1 - y;
            int rowBase = glY * width * 4;
            for (int x = 0; x < width; x++) {
                int i = rowBase + x * 4;
                int r = rgbaFlipped.get(i) & 0xFF;
                int g = rgbaFlipped.get(i + 1) & 0xFF;
                int b = rgbaFlipped.get(i + 2) & 0xFF;

                int rgb565 = ((r & 0xF8) << 8) | ((g & 0xFC) << 3) | (b >> 3);
                out[outIdx++] = (byte) ((rgb565 >> 8) & 0xFF);
                out[outIdx++] = (byte) (rgb565 & 0xFF);
            }
        }
        return out;
    }

    /**
     * Computes standard CRC-16/CCITT checksum for realistic RF packet integrity verification.
     */
    public static int computeCrc16(byte[] data, int offset, int length) {
        int crc = 0xFFFF;
        int end = Math.min(data.length, offset + length);
        for (int i = offset; i < end; i++) {
            crc ^= (data[i] & 0xFF) << 8;
            for (int bit = 0; bit < 8; bit++) {
                if ((crc & 0x8000) != 0) {
                    crc = ((crc << 1) ^ 0x1021) & 0xFFFF;
                } else {
                    crc = (crc << 1) & 0xFFFF;
                }
            }
        }
        return crc & 0xFFFF;
    }
}
