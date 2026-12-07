package kz.ffloppa.create_distant_communications.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class ClientHooks {
    private ClientHooks() {
    }

    public static void openOperatorScreen(BlockPos stationPos) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new AnalogOperatorScreen(stationPos));
    }

    public static void openProcessorConfigScreen(BlockPos processorPos) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ProcessorConfigScreen(processorPos));
    }

    public static void registerActiveCamera(BlockPos cameraPos, boolean streamingActive) {
        ClientCameraCaptureManager.setCameraState(cameraPos, streamingActive);
    }

    public static void unregisterActiveCamera(BlockPos cameraPos) {
        ClientCameraCaptureManager.removeCamera(cameraPos);
    }

    public static void onVideoStripReceived(BlockPos receiverPos, int frameId, int stripIndex, int totalStrips, byte[] stripData) {
        ClientVideoFrameCache.onStripReceived(receiverPos, frameId, stripIndex, totalStrips, stripData);
    }

    public static void onTelemetryReceived(BlockPos receiverPos, boolean connected, int channel, float distance,
                                            float signalQuality, float rainLevel, float thunderLevel,
                                            float lightningFlash, int bytesPerSec, float packetLoss,
                                            byte[] channelConfigBytes) {
        ClientVideoFrameCache.onTelemetryReceived(
                receiverPos, connected, channel, distance, signalQuality,
                rainLevel, thunderLevel, lightningFlash, bytesPerSec, packetLoss, channelConfigBytes
        );
    }
}
