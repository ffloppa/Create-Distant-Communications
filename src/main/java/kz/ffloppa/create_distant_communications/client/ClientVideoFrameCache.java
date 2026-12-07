package kz.ffloppa.create_distant_communications.client;

import com.mojang.blaze3d.platform.NativeImage;
import kz.ffloppa.create_distant_communications.AnalogVideo;
import kz.ffloppa.create_distant_communications.Create_distant_communications;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogSignalReciever;
import kz.ffloppa.create_distant_communications.blocks.base.AnalogTier;
import kz.ffloppa.create_distant_communications.data.ChannelConfig;
import kz.ffloppa.create_distant_communications.radio.SignalMetrics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = Create_distant_communications.MODID, value = Dist.CLIENT)
public final class ClientVideoFrameCache {
    public static class VideoFeed {
        private final BlockPos receiverPos;
        private final ResourceLocation textureLocation;
        private final DynamicTexture texture;
        private SignalMetrics metrics = new SignalMetrics();
        private List<ChannelConfig> channelConfigs = ChannelConfig.defaults();
        private long lastStripTimeMs = 0L;

        public VideoFeed(BlockPos receiverPos) {
            this.receiverPos = receiverPos;
            this.texture = new DynamicTexture(AnalogVideo.WIDTH, AnalogVideo.HEIGHT, false);
            NativeImage img = this.texture.getPixels();
            if (img != null) {
                img.fillRect(0, 0, AnalogVideo.WIDTH, AnalogVideo.HEIGHT, 0xFF101216);
            }
            this.texture.upload();
            String path = "analog_feed_" + receiverPos.getX() + "_" + receiverPos.getY() + "_" + receiverPos.getZ();
            path = path.replace('-', 'n');
            this.textureLocation = ResourceLocation.fromNamespaceAndPath(Create_distant_communications.MODID, path);
            Minecraft.getInstance().getTextureManager().register(this.textureLocation, this.texture);
        }

        public ResourceLocation getTextureLocation() {
            return textureLocation;
        }

        public SignalMetrics getMetrics() {
            return metrics;
        }

        public List<ChannelConfig> getChannelConfigs() {
            return channelConfigs;
        }

        public boolean hasRecentVideo() {
            return System.currentTimeMillis() - lastStripTimeMs < 3000L;
        }

        private AnalogTier getReceiverTier() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.isLoaded(receiverPos)
                    && mc.level.getBlockEntity(receiverPos) instanceof AnalogSignalReciever rx) {
                return rx.getTier();
            }
            return AnalogTier.IRON;
        }

        public float getEffectiveRainLevel(float partialTicks) {
            Minecraft mc = Minecraft.getInstance();
            float clientRain = mc.level != null ? mc.level.getRainLevel(partialTicks) : 0f;
            if (mc.level != null && mc.level.isRaining()) {
                clientRain = Math.max(clientRain, 0.5f);
            }
            float shielded = clientRain * (1.0f - getReceiverTier().getWeatherShielding());
            return Math.max(metrics.getRainLevel(), shielded);
        }

        public float getEffectiveThunderLevel(float partialTicks) {
            Minecraft mc = Minecraft.getInstance();
            float clientThunder = mc.level != null ? mc.level.getThunderLevel(partialTicks) : 0f;
            if (mc.level != null && mc.level.isThundering()) {
                clientThunder = Math.max(clientThunder, 0.7f);
            }
            float shielded = clientThunder * (1.0f - getReceiverTier().getWeatherShielding());
            return Math.max(metrics.getThunderLevel(), shielded);
        }

        public float getEffectiveLightningFlash() {
            Minecraft mc = Minecraft.getInstance();
            float clientFlash = (mc.level != null && mc.level.getSkyFlashTime() > 0) ? 1.0f : 0f;
            float shielded = clientFlash * (1.0f - getReceiverTier().getWeatherShielding() * 0.75f);
            return Math.max(metrics.getLightningFlash(), shielded);
        }

        public float getEffectiveSignalQuality() {
            if (!metrics.isConnected() && !hasRecentVideo()) {
                return 0f;
            }
            return hasRecentVideo() ? Math.max(0.05f, metrics.getSignalQuality()) : metrics.getSignalQuality();
        }

        public void applyStrip(int stripIndex, int totalStrips, byte[] pixels) {
            NativeImage img = texture.getPixels();
            if (img == null || totalStrips <= 0) {
                return;
            }
            int stripHeight = Math.max(1, AnalogVideo.HEIGHT / totalStrips);
            decodeStripIntoNativeImage(img, stripIndex, stripHeight, pixels);
            texture.upload();
            lastStripTimeMs = System.currentTimeMillis();
        }

        private static void decodeStripIntoNativeImage(NativeImage img, int stripIndex, int stripHeight, byte[] rgb565) {
            if (img == null || rgb565 == null || rgb565.length < 2) {
                return;
            }
            int width = img.getWidth();
            int height = img.getHeight();
            int startY = stripIndex * stripHeight;
            int rows = Math.min(stripHeight, height - startY);
            if (rows <= 0) {
                return;
            }

            int inIdx = 0;
            for (int row = 0; row < rows; row++) {
                int y = startY + row;
                for (int x = 0; x < width; x++) {
                    if (inIdx + 1 >= rgb565.length) {
                        return;
                    }
                    int hi = rgb565[inIdx++] & 0xFF;
                    int lo = rgb565[inIdx++] & 0xFF;
                    int packed = (hi << 8) | lo;

                    int r5 = (packed >> 11) & 0x1F;
                    int g6 = (packed >> 5) & 0x3F;
                    int b5 = packed & 0x1F;

                    int r = (r5 << 3) | (r5 >> 2);
                    int g = (g6 << 2) | (g6 >> 4);
                    int b = (b5 << 3) | (b5 >> 2);

                    int abgr = 0xFF000000 | (b << 16) | (g << 8) | r;
                    img.setPixelRGBA(x, y, abgr);
                }
            }
        }

        public void close() {
            Minecraft.getInstance().getTextureManager().release(textureLocation);
            texture.close();
        }
    }

    private static final Map<BlockPos, VideoFeed> FEEDS = new ConcurrentHashMap<>();

    private ClientVideoFrameCache() {
    }

    public static VideoFeed getOrCreateFeed(BlockPos receiverPos) {
        return FEEDS.computeIfAbsent(receiverPos.immutable(), VideoFeed::new);
    }

    public static void onStripReceived(BlockPos receiverPos, int frameId, int stripIndex, int totalStrips, byte[] stripData) {
        VideoFeed feed = getOrCreateFeed(receiverPos);
        feed.applyStrip(stripIndex, totalStrips, stripData);
    }

    public static void onTelemetryReceived(BlockPos receiverPos, boolean connected, int channel, float distance,
                                            float signalQuality, float rainLevel, float thunderLevel,
                                            float lightningFlash, int bytesPerSec, float packetLoss,
                                            byte[] channelConfigBytes) {
        VideoFeed feed = getOrCreateFeed(receiverPos);
        feed.metrics = new SignalMetrics(
                connected, channel, distance, signalQuality,
                rainLevel, thunderLevel, lightningFlash, bytesPerSec, packetLoss
        );
        if (channelConfigBytes != null && channelConfigBytes.length > 0) {
            feed.channelConfigs = ChannelConfig.decodeList(channelConfigBytes);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clearAll();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            clearAll();
        }
    }

    private static void clearAll() {
        for (VideoFeed feed : FEEDS.values()) {
            feed.close();
        }
        FEEDS.clear();
        AnalogMonitorRenderer.clearCache();
    }
}
