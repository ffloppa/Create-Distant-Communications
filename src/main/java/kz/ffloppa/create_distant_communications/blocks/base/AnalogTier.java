package kz.ffloppa.create_distant_communications.blocks.base;

import net.minecraft.ChatFormatting;

public enum AnalogTier {
    WOOD("wood", "Wood", ChatFormatting.GOLD, 150.0, 0.0f, 0.78f, 1.30f, 4, 16384, 4, 20.0, 0.15f),
    IRON("iron", "Iron", ChatFormatting.GRAY, 500.0, 0.40f, 1.00f, 1.00f, 2, 65536, 6, 10.0, 0.25f),
    DIAMOND("diamond", "Diamond", ChatFormatting.AQUA, 1200.0, 0.80f, 1.15f, 0.50f, 1, 131072, 8, 5.0, 0.40f);

    private final String idPrefix;
    private final String displayName;
    private final ChatFormatting color;
    private final double maxRange;
    private final float weatherShielding;
    private final float signalGain;
    private final float obstacleMultiplier;
    private final int cameraIntervalTicks;
    private final int senderBytesPerTick;
    private final int processorChannels;
    private final double resistance;
    private final float minCurrent;

    AnalogTier(String idPrefix, String displayName, ChatFormatting color,
               double maxRange, float weatherShielding, float signalGain, float obstacleMultiplier,
               int cameraIntervalTicks, int senderBytesPerTick, int processorChannels,
               double resistance, float minCurrent) {
        this.idPrefix = idPrefix;
        this.displayName = displayName;
        this.color = color;
        this.maxRange = maxRange;
        this.weatherShielding = weatherShielding;
        this.signalGain = signalGain;
        this.obstacleMultiplier = obstacleMultiplier;
        this.cameraIntervalTicks = cameraIntervalTicks;
        this.senderBytesPerTick = senderBytesPerTick;
        this.processorChannels = processorChannels;
        this.resistance = resistance;
        this.minCurrent = minCurrent;
    }

    public String getIdPrefix() {
        return idPrefix;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public double getMaxRange() {
        return maxRange;
    }

    public float getWeatherShielding() {
        return weatherShielding;
    }

    public float getSignalGain() {
        return signalGain;
    }

    public float getObstacleMultiplier() {
        return obstacleMultiplier;
    }

    public int getCameraIntervalTicks() {
        return cameraIntervalTicks;
    }

    public int getCameraFps() {
        return 20 / Math.max(1, cameraIntervalTicks);
    }

    public int getSenderBytesPerTick() {
        return senderBytesPerTick;
    }

    public int getProcessorChannels() {
        return processorChannels;
    }

    public double getResistance() {
        return resistance;
    }

    public float getMinCurrent() {
        return minCurrent;
    }

    public static double combineRange(AnalogTier a, AnalogTier b) {
        return (a.maxRange + b.maxRange) * 0.5;
    }

    public static float combineWeatherShielding(AnalogTier a, AnalogTier b) {
        return (a.weatherShielding + b.weatherShielding) * 0.5f;
    }

    public static float combineObstacleMult(AnalogTier a, AnalogTier b) {
        return (a.obstacleMultiplier + b.obstacleMultiplier) * 0.5f;
    }

    public static float combineSignalGain(AnalogTier a, AnalogTier b) {
        return Math.min(a.signalGain, b.signalGain) * 0.5f + Math.max(a.signalGain, b.signalGain) * 0.5f;
    }
}
