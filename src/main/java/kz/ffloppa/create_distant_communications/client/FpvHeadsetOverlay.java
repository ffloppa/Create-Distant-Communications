package kz.ffloppa.create_distant_communications.client;

import kz.ffloppa.create_distant_communications.Create_distant_communications;
import kz.ffloppa.create_distant_communications.items.FpvHeadsetItem;
import kz.ffloppa.create_distant_communications.radio.SignalMetrics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;

@EventBusSubscriber(modid = Create_distant_communications.MODID, value = Dist.CLIENT)
public final class FpvHeadsetOverlay {
    private FpvHeadsetOverlay() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiLayerEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || mc.options.hideGui) {
            return;
        }

        ItemStack helmet = mc.player.getItemBySlot(EquipmentSlot.HEAD);
        BlockPos boundPos = FpvHeadsetItem.getBoundReceiverPos(helmet, mc.level);
        if (boundPos == null) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int screenW = mc.getWindow().getGuiScaledWidth();
        int pipW = 144;
        int pipH = 108;
        int x = screenW - pipW - 10;
        int y = 10;

        graphics.fill(x - 3, y - 3, x + pipW + 3, y + pipH + 22, 0xCC0D1117);
        graphics.renderOutline(x - 3, y - 3, pipW + 6, pipH + 25, 0xFF4C5B6E);

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        ClientVideoFrameCache.VideoFeed feed = ClientVideoFrameCache.getOrCreateFeed(boundPos);
        AnalogOperatorScreen.drawFeedQuad(graphics, feed, x, y, pipW, pipH, partialTick);

        SignalMetrics metrics = feed.getMetrics();
        String weather = AnalogOperatorScreen.getWeatherText(
                feed.getEffectiveRainLevel(partialTick),
                feed.getEffectiveThunderLevel(partialTick)
        );
        String hudText = String.format("FPV CH%d %d%% [%s]",
                metrics.getChannel(),
                Math.round(metrics.getSignalQuality() * 100f),
                weather);
        graphics.drawString(mc.font, hudText, x + 2, y + pipH + 6,
                metrics.isConnected() ? 0xFF7EE787 : 0xFFFF7B72, false);
    }
}
