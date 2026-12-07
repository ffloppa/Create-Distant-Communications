package kz.ffloppa.create_distant_communications.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import kz.ffloppa.create_distant_communications.data.ChannelConfig;
import kz.ffloppa.create_distant_communications.data.InputData;
import kz.ffloppa.create_distant_communications.network.C2SOperatorInputPacket;
import kz.ffloppa.create_distant_communications.network.C2SUpdateChannelsPacket;
import kz.ffloppa.create_distant_communications.radio.SignalMetrics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class AnalogOperatorScreen extends Screen {
    private final BlockPos stationPos;
    private final boolean[] toggledChannels = new boolean[ChannelConfig.MAX_SLOT_COUNT];
    private final boolean[] activeChannels = new boolean[ChannelConfig.MAX_SLOT_COUNT];
    private final List<Button> channelButtons = new ArrayList<>();
    private List<ChannelConfig> editableChannels = ChannelConfig.defaults();
    private int txTickCounter = 0;

    public AnalogOperatorScreen(BlockPos stationPos) {
        super(Component.translatable("screen.create_distant_communications.operator"));
        this.stationPos = stationPos.immutable();
    }

    private int rowStep() {
        return editableChannels.size() > 6 ? 24 : 29;
    }

    private int panelWidth() {
        return 392;
    }

    private int panelHeight() {
        return Math.max(236, 44 + editableChannels.size() * rowStep());
    }

    @Override
    protected void init() {
        super.init();
        channelButtons.clear();

        ClientVideoFrameCache.VideoFeed feed = ClientVideoFrameCache.getOrCreateFeed(stationPos);
        if (!feed.getChannelConfigs().isEmpty()) {
            editableChannels = new ArrayList<>(feed.getChannelConfigs());
        }

        rebuildChannelButtons();
    }

    private void rebuildChannelButtons() {
        this.clearWidgets();
        channelButtons.clear();

        int panelW = panelWidth();
        int panelH = panelHeight();
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;
        int step = rowStep();

        int controlsX = left + 230;
        int controlsY = top + 28;

        for (int i = 0; i < editableChannels.size(); i++) {
            final int slot = i;
            int rowY = controlsY + i * step;
            String label = editableChannels.get(slot).label();

            Button chBtn = addRenderableWidget(Button.builder(Component.literal(label), btn -> {
                toggledChannels[slot] = !toggledChannels[slot];
                sendCurrentInputs();
            }).bounds(controlsX, rowY, 54, 20).build());
            channelButtons.add(chBtn);

            addRenderableWidget(Button.builder(Component.literal("Bind"), btn -> bindHeldItemToSlot(slot))
                    .bounds(controlsX + 102, rowY, 44, 20).build());
        }
    }

    private void bindHeldItemToSlot(int slot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || slot < 0 || slot >= editableChannels.size()) {
            return;
        }
        ItemStack main = mc.player.getMainHandItem();
        ItemStack off = mc.player.getOffhandItem();
        if (main.isEmpty()) {
            return;
        }
        ResourceLocation f1 = BuiltInRegistries.ITEM.getKey(main.getItem());
        ResourceLocation f2 = !off.isEmpty()
                ? BuiltInRegistries.ITEM.getKey(off.getItem())
                : ResourceLocation.withDefaultNamespace("redstone");
        ChannelConfig old = editableChannels.get(slot);
        editableChannels.set(slot, new ChannelConfig(old.keyCode(), old.label(), f1, f2));
        PacketDistributor.sendToServer(new C2SUpdateChannelsPacket(stationPos, ChannelConfig.encodeList(editableChannels)));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean matched = false;
        for (int i = 0; i < editableChannels.size(); i++) {
            if (editableChannels.get(i).keyCode() == keyCode) {
                if (!activeChannels[i]) {
                    activeChannels[i] = true;
                    matched = true;
                }
            }
        }
        if (matched) {
            sendCurrentInputs();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        boolean matched = false;
        for (int i = 0; i < editableChannels.size(); i++) {
            if (editableChannels.get(i).keyCode() == keyCode) {
                boolean nowActive = toggledChannels[i];
                if (activeChannels[i] != nowActive) {
                    activeChannels[i] = nowActive;
                    matched = true;
                }
            }
        }
        if (matched) {
            sendCurrentInputs();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public void tick() {
        super.tick();
        Minecraft mc = Minecraft.getInstance();
        ClientVideoFrameCache.VideoFeed feed = ClientVideoFrameCache.getOrCreateFeed(stationPos);
        List<ChannelConfig> synced = feed.getChannelConfigs();
        if (!synced.isEmpty() && !synced.equals(editableChannels)) {
            boolean sizeChanged = synced.size() != editableChannels.size();
            editableChannels = new ArrayList<>(synced);
            if (sizeChanged) {
                rebuildChannelButtons();
            } else {
                for (int i = 0; i < channelButtons.size() && i < editableChannels.size(); i++) {
                    channelButtons.get(i).setMessage(Component.literal(editableChannels.get(i).label()));
                }
            }
        }

        long window = mc.getWindow().getWindow();
        boolean changed = false;
        boolean anyActive = false;
        for (int i = 0; i < editableChannels.size(); i++) {
            boolean keyDown = InputConstants.isKeyDown(window, editableChannels.get(i).keyCode());
            boolean nowActive = keyDown || toggledChannels[i];
            if (nowActive != activeChannels[i]) {
                activeChannels[i] = nowActive;
                changed = true;
            }
            if (nowActive) {
                anyActive = true;
            }
        }

        txTickCounter++;
        if (changed || (anyActive && txTickCounter % 4 == 0)) {
            sendCurrentInputs();
        }
    }

    private void sendCurrentInputs() {
        List<InputData.ChannelCommand> cmds = new ArrayList<>();
        for (int i = 0; i < editableChannels.size(); i++) {
            ChannelConfig cfg = editableChannels.get(i);
            cmds.add(new InputData.ChannelCommand(cfg.freq1(), cfg.freq2(), activeChannels[i] ? 15 : 0));
        }
        PacketDistributor.sendToServer(new C2SOperatorInputPacket(stationPos, new InputData(cmds).toBytes()));
    }

    @Override
    public void removed() {
        for (int i = 0; i < activeChannels.length; i++) {
            activeChannels[i] = false;
            toggledChannels[i] = false;
        }
        sendCurrentInputs();
        super.removed();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x88000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int panelW = panelWidth();
        int panelH = panelHeight();
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;
        int step = rowStep();

        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        graphics.fill(left, top, left + panelW, top + panelH, 0xF014181E);
        graphics.renderOutline(left, top, panelW, panelH, 0xFF4C5B6E);
        graphics.drawString(this.font, this.title, left + 10, top + 8, 0xFFE6EDF3);

        int viewX = left + 10;
        int viewY = top + 24;
        int viewW = 208;
        int viewH = 156;

        graphics.fill(viewX - 2, viewY - 2, viewX + viewW + 2, viewY + viewH + 2, 0xFF0A0C10);

        ClientVideoFrameCache.VideoFeed feed = ClientVideoFrameCache.getOrCreateFeed(stationPos);
        drawFeedQuad(graphics, feed, viewX, viewY, viewW, viewH, partialTick);

        SignalMetrics metrics = feed.getMetrics();
        int infoY = viewY + viewH + 8;
        String weatherBadge = getWeatherText(feed.getEffectiveRainLevel(partialTick), feed.getEffectiveThunderLevel(partialTick));
        int qualityPct = Math.round(metrics.getSignalQuality() * 100f);
        String line1 = String.format("CH %d | SIG %d%% | DIST %.0fm | %s",
                metrics.getChannel(), qualityPct, metrics.getDistance(), weatherBadge);
        String line2 = String.format("RATE %.1f KB/s | %s",
                metrics.getBytesPerSecond() / 1024f,
                metrics.isConnected() ? "LINK UP" : "NO SIGNAL");

        graphics.drawString(this.font, line1, viewX, infoY, 0xFFB8D4E8);
        graphics.drawString(this.font, line2, viewX, infoY + 12, metrics.isConnected() ? 0xFF7EE787 : 0xFFFF7B72);

        for (var renderable : this.renderables) {
            renderable.render(graphics, mouseX, mouseY, partialTick);
        }

        int controlsX = left + 230;
        int controlsY = top + 28;
        for (int i = 0; i < editableChannels.size(); i++) {
            int rowY = controlsY + i * step;
            int color = activeChannels[i] ? 0xFF3FB950 : 0xFF30363D;
            graphics.fill(left + 221, rowY + 4, left + 227, rowY + 16, color);

            ChannelConfig cfg = editableChannels.get(i);
            Item item1 = BuiltInRegistries.ITEM.getOptional(cfg.freq1()).orElse(Items.AIR);
            Item item2 = BuiltInRegistries.ITEM.getOptional(cfg.freq2()).orElse(Items.AIR);

            graphics.fill(controlsX + 58, rowY + 1, controlsX + 76, rowY + 19, 0xFF0A0C10);
            graphics.renderOutline(controlsX + 58, rowY + 1, 18, 18, 0xFF30363D);
            graphics.renderItem(new ItemStack(item1), controlsX + 59, rowY + 2);

            graphics.fill(controlsX + 79, rowY + 1, controlsX + 97, rowY + 19, 0xFF0A0C10);
            graphics.renderOutline(controlsX + 79, rowY + 1, 18, 18, 0xFF30363D);
            graphics.renderItem(new ItemStack(item2), controlsX + 80, rowY + 2);
        }
    }

    public static void drawFeedQuad(GuiGraphics graphics, ClientVideoFrameCache.VideoFeed feed,
                                    int x, int y, int w, int h, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        ShaderInstance shader = AnalogShaders.getAnalogInterferenceShader();
        RenderSystem.setShaderTexture(0, feed.getTextureLocation());
        RenderSystem.disableDepthTest();

        if (shader != null) {
            float gameTime = mc.level != null ? ((mc.level.getGameTime() % 24000L) / 24000.0f) : 0f;
            AnalogShaders.prepareUniforms(
                    gameTime,
                    feed.getEffectiveRainLevel(partialTick),
                    feed.getEffectiveThunderLevel(partialTick),
                    feed.getEffectiveSignalQuality(),
                    feed.getEffectiveLightningFlash()
            );
            RenderSystem.setShader(() -> shader);
        } else {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        }

        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        builder.addVertex(pose, x, y + h, 0).setUv(0f, 1f).setColor(255, 255, 255, 255);
        builder.addVertex(pose, x + w, y + h, 0).setUv(1f, 1f).setColor(255, 255, 255, 255);
        builder.addVertex(pose, x + w, y, 0).setUv(1f, 0f).setColor(255, 255, 255, 255);
        builder.addVertex(pose, x, y, 0).setUv(0f, 0f).setColor(255, 255, 255, 255);
        BufferUploader.drawWithShader(builder.buildOrThrow());
        RenderSystem.enableDepthTest();
    }

    public static String getWeatherText(float rain, float thunder) {
        if (thunder > 0.2f) {
            return "THUNDER";
        }
        if (rain > 0.1f) {
            return "RAIN";
        }
        return "CLEAR";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
