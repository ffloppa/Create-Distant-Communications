package kz.ffloppa.create_distant_communications.data;

import kz.ffloppa.create_distant_communications.utils.DataRecieveType;
import org.jetbrains.annotations.NotNull;

public class StringData implements DataType {
    private String data;

    public StringData(String data) {
        this.data = data;
    }

    @Override
    public @NotNull DataRecieveType getType() {
        return DataRecieveType.TEXT;
    }

    @Override
    public byte[] getBytes() {
        return data.getBytes();
    }

    @Override
    public int getSize() {
        return data.getBytes().length;
    }
}
