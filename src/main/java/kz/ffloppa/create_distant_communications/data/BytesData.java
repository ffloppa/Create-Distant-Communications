package kz.ffloppa.create_distant_communications.data;

import kz.ffloppa.create_distant_communications.utils.DataRecieveType;
import org.jetbrains.annotations.NotNull;

public class BytesData implements DataType {
    private byte[] data;

    public BytesData(byte[] data) {
        this.data = data;
    }

    @Override
    public @NotNull DataRecieveType getType() {
        return DataRecieveType.RAW;
    }

    @Override
    public byte[] getBytes() {
        return data;
    }

    @Override
    public int getSize() {
        return data.length;
    }
}
