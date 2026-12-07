package kz.ffloppa.create_distant_communications.utils;

public enum DataRecieveType {
    NONE("None", 0),
    RAW("Raw", 512),
    INPUT("Input", 256),
    TEXT("String", 256),
    PING("Ping", 64),
    VIDEO_STRIP("VideoStrip", 2048);

    final int capacity;
    final String name;

    DataRecieveType(String name, int capacity) {
        this.capacity = capacity;
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }
}
