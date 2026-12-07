package kz.ffloppa.create_distant_communications.data;

import kz.ffloppa.create_distant_communications.utils.DataRecieveType;
import org.jetbrains.annotations.NotNull;

public interface DataType {
    @NotNull
    DataRecieveType getType();

    byte[] getBytes();

    int getSize();
}
