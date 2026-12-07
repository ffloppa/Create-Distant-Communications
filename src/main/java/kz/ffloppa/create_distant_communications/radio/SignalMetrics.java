package kz.ffloppa.create_distant_communications.radio;

public class SignalMetrics {
    private boolean connected;
    private int channel;
    private float distance;
    private float signalQuality;
    private float rainLevel;
    private float thunderLevel;
    private float lightningFlash;
    private int bytesPerSecond;
    private float packetLossRate;

    public SignalMetrics() {
    }

    public SignalMetrics(boolean connected, int channel, float distance, float signalQuality,
                         float rainLevel, float thunderLevel, float lightningFlash,
                         int bytesPerSecond, float packetLossRate) {
        this.connected = connected;
        this.channel = channel;
        this.distance = distance;
        this.signalQuality = signalQuality;
        this.rainLevel = rainLevel;
        this.thunderLevel = thunderLevel;
        this.lightningFlash = lightningFlash;
        this.bytesPerSecond = bytesPerSecond;
        this.packetLossRate = packetLossRate;
    }

    public SignalMetrics copy() {
        return new SignalMetrics(
                connected, channel, distance, signalQuality,
                rainLevel, thunderLevel, lightningFlash,
                bytesPerSecond, packetLossRate
        );
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public int getChannel() {
        return channel;
    }

    public void setChannel(int channel) {
        this.channel = channel;
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = distance;
    }

    public float getSignalQuality() {
        return signalQuality;
    }

    public void setSignalQuality(float signalQuality) {
        this.signalQuality = signalQuality;
    }

    public float getRainLevel() {
        return rainLevel;
    }

    public void setRainLevel(float rainLevel) {
        this.rainLevel = rainLevel;
    }

    public float getThunderLevel() {
        return thunderLevel;
    }

    public void setThunderLevel(float thunderLevel) {
        this.thunderLevel = thunderLevel;
    }

    public float getLightningFlash() {
        return lightningFlash;
    }

    public void setLightningFlash(float lightningFlash) {
        this.lightningFlash = lightningFlash;
    }

    public int getBytesPerSecond() {
        return bytesPerSecond;
    }

    public void setBytesPerSecond(int bytesPerSecond) {
        this.bytesPerSecond = bytesPerSecond;
    }

    public float getPacketLossRate() {
        return packetLossRate;
    }

    public void setPacketLossRate(float packetLossRate) {
        this.packetLossRate = packetLossRate;
    }
}
