package kz.ffloppa.create_distant_communications.client;

import com.mojang.blaze3d.platform.InputConstants;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogSignalProcessor;
import kz.ffloppa.create_distant_communications.blocks.base.AnalogTier;
import kz.ffloppa.create_distant_communications.data.ChannelConfig;
import kz.ffloppa.create_distant_communications.data.InputData;
import kz.ffloppa.create_distant_communications.network.C2SOperatorInputPacket;
import kz.ffloppa.create_distant_communications.network.C2SUpdateChannelsPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ProcessorConfigScreen extends Screen {
    private final BlockPos processorPos;
    private final AnalogTier processorTier;
    private List<ChannelConfig> channels;
    private final List<Button> keyButtons = new ArrayList<>();
    private final boolean[] testActive = new boolean[ChannelConfig.MAX_SLOT_COUNT];
    private int rebindingSlot = -1;
    private int tickCounter = 0;

    public ProcessorConfigScreen(BlockPos processorPos) {
        super(Component.translatable("screen.create_distant_communications.processor"));
        this.processorPos = processorPos.immutable();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getBlockEntity(this.processorPos) instanceof AnalogSignalProcessor proc) {
            this.processorTier = proc.getTier();
            this.channels = new ArrayList<>(proc.getChannelConfigs());
        } else {
            this.processorTier = AnalogTier.IRON;
            this.channels = ChannelConfig.defaults();
        }
    }

    private int rowStep() {
        return channels.size() > 6 ? 24 : 28;
    }

    private int panelWidth() {
        return 340;
    }

    private int panelHeight() {
        return 68 + channels.size() * rowStep();
    }

    @Override
    protected void init() {
        super.init();
        keyButtons.clear();

        int panelW = panelWidth();
        int panelH = panelHeight();
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;
        int step = rowStep();

        for (int i = 0; i < channels.size(); i++) {
            final int slot = i;
            int rowY = top + 30 + i * step;
            ChannelConfig cfg = channels.get(slot);

            Button keyBtn = addRenderableWidget(Button.builder(
                    Component.literal(formatKeyButton(slot, cfg)),
                    btn -> {
                        rebindingSlot = (rebindingSlot == slot) ? -1 : slot;
                        refreshKeyButtonLabels();
                    }
            ).bounds(left + 12, rowY, 82, 20).build());
            keyButtons.add(keyBtn);

            addRenderableWidget(Button.builder(Component.literal("F1"), btn -> bindHeldItem(slot, true))
                    .bounds(left + 148, rowY, 28, 20).build());

            addRenderableWidget(Button.builder(Component.literal("F2"), btn -> bindHeldItem(slot, false))
                    .bounds(left + 180, rowY, 28, 20).build());

            addRenderableWidget(Button.builder(Component.literal("Test"), btn -> {
                testActive[slot] = !testActive[slot];
                sendTestInputs();
            }).bounds(left + 216, rowY, 48, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Reset Defaults"), btn -> {
            channels = ChannelConfig.defaultsForCount(processorTier.getProcessorChannels());
            rebindingSlot = -1;
            refreshKeyButtonLabels();
            saveChannels();
        }).bounds(left + 12, top + panelH - 28, 110, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), btn -> this.onClose())
                .bounds(left + panelW - 72, top + panelH - 28, 60, 20).build());
    }

    private String formatKeyButton(int slot, ChannelConfig cfg) {
        if (rebindingSlot == slot) {
            return "> Press Key <";
        }
        return "Key: " + cfg.label();
    }

    private void refreshKeyButtonLabels() {
        for (int i = 0; i < keyButtons.size() && i < channels.size(); i++) {
            keyButtons.get(i).setMessage(Component.literal(formatKeyButton(i, channels.get(i))));
        }
    }

    private void bindHeldItem(int slot, boolean firstSlot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || slot < 0 || slot >= channels.size()) {
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        ResourceLocation itemId = held.isEmpty()
                ? ResourceLocation.withDefaultNamespace("air")
                : BuiltInRegistries.ITEM.getKey(held.getItem());
        ChannelConfig old = channels.get(slot);
        ChannelConfig updated = firstSlot
                ? new ChannelConfig(old.keyCode(), old.label(), itemId, old.freq2())
                : new ChannelConfig(old.keyCode(), old.label(), old.freq1(), itemId);
        channels.set(slot, updated);
        saveChannels();
    }

    private void saveChannels() {
        PacketDistributor.sendToServer(new C2SUpdateChannelsPacket(processorPos, ChannelConfig.encodeList(channels)));
    }

    private void sendTestInputs() {
        List<InputData.ChannelCommand> cmds = new ArrayList<>();
        for (int i = 0; i < channels.size(); i++) {
            ChannelConfig cfg = channels.get(i);
            cmds.add(new InputData.ChannelCommand(cfg.freq1(), cfg.freq2(), testActive[i] ? 15 : 0));
        }
        PacketDistributor.sendToServer(new C2SOperatorInputPacket(processorPos, new InputData(cmds).toBytes()));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (rebindingSlot >= 0 && rebindingSlot < channels.size()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                rebindingSlot = -1;
                refreshKeyButtonLabels();
                return true;
            }
            String keyName = InputConstants.getKey(keyCode, scanCode).getDisplayName().getString().toUpperCase();
            if (keyName.length() > 7) {
                keyName = keyName.substring(0, 7);
            }
            ChannelConfig old = channels.get(rebindingSlot);
            channels.set(rebindingSlot, new ChannelConfig(keyCode, keyName, old.freq1(), old.freq2()));
            rebindingSlot = -1;
            refreshKeyButtonLabels();
            saveChannels();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void tick() {
        super.tick();
        tickCounter++;
        boolean anyTest = false;
        for (int i = 0; i < channels.size(); i++) {
            if (testActive[i]) {
                anyTest = true;
                break;
            }
        }
        if (anyTest && tickCounter % 4 == 0) {
            sendTestInputs();
        }
    }

    @Override
    public void removed() {
        for (int i = 0; i < testActive.length; i++) {
            testActive[i] = false;
        }
        sendTestInputs();
        super.removed();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x88000000);
        int panelW = panelWidth();
        int panelH = panelHeight();
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;
        graphics.fill(left, top, left + panelW, top + panelH, 0xF014181E);
        graphics.renderOutline(left, top, panelW, panelH, 0xFF4C5B6E);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int panelW = panelWidth();
        int panelH = panelHeight();
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;
        int step = rowStep();

        String titleText = this.title.getString() + " [" + processorTier.getDisplayName() + "]";
        graphics.drawString(this.font, titleText, left + 12, top + 10, 0xFFE6EDF3);

        for (int i = 0; i < channels.size(); i++) {
            int rowY = top + 30 + i * step;
            ChannelConfig cfg = channels.get(i);

            Item item1 = BuiltInRegistries.ITEM.getOptional(cfg.freq1()).orElse(Items.AIR);
            Item item2 = BuiltInRegistries.ITEM.getOptional(cfg.freq2()).orElse(Items.AIR);

            graphics.fill(left + 99, rowY + 1, left + 117, rowY + 19, 0xFF0A0C10);
            graphics.renderOutline(left + 99, rowY + 1, 18, 18, 0xFF30363D);
            graphics.renderItem(new ItemStack(item1), left + 100, rowY + 2);

            graphics.fill(left + 121, rowY + 1, left + 139, rowY + 19, 0xFF0A0C10);
            graphics.renderOutline(left + 121, rowY + 1, 18, 18, 0xFF30363D);
            graphics.renderItem(new ItemStack(item2), left + 122, rowY + 2);

            int ledColor = testActive[i] ? 0xFF3FB950 : 0xFF30363D;
            graphics.fill(left + 272, rowY + 4, left + 280, rowY + 16, ledColor);
            graphics.drawString(this.font, testActive[i] ? "ON" : "IDLE", left + 286, rowY + 6,
                    testActive[i] ? 0xFF7EE787 : 0xFF8B949E, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
