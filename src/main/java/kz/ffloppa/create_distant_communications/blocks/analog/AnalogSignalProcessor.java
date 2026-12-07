package kz.ffloppa.create_distant_communications.blocks.analog;

import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler;
import kz.ffloppa.create_distant_communications.blocks.base.AbstractAnalogDevice;
import kz.ffloppa.create_distant_communications.blocks.base.AnalogBEBehaivor;
import kz.ffloppa.create_distant_communications.data.ChannelConfig;
import kz.ffloppa.create_distant_communications.data.InputData;
import kz.ffloppa.create_distant_communications.data.VideoStripData;
import kz.ffloppa.create_distant_communications.items.FpvHeadsetItem;
import kz.ffloppa.create_distant_communications.utils.AnalogWireHelper;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import java.util.*;

public class AnalogSignalProcessor extends AnalogBEBehaivor {
    private static final long LINK_TIMEOUT_TICKS = 40L;
    private static final int WIRE_DISCOVERY_MAX_HOPS = 3;

    private final List<AnalogSignalBroadcaster> broadcasters = new ArrayList<>();
    private final List<AbstractAnalogDevice> devices = new ArrayList<>();
    private final Map<Couple<RedstoneLinkNetworkHandler.Frequency>, RemoteLinkTransmitter> transmitters = new HashMap<>();
    private List<ChannelConfig> channelConfigs;

    public AnalogSignalProcessor(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
        this.channelConfigs = ChannelConfig.defaultsForCount(getTier().getProcessorChannels());
    }

    public List<ChannelConfig> getChannelConfigs() {
        int expected = getTier().getProcessorChannels();
        if (channelConfigs == null || channelConfigs.size() != expected) {
            channelConfigs = ChannelConfig.normalizeToCount(channelConfigs, expected);
        }
        return Collections.unmodifiableList(channelConfigs);
    }

    public void setChannelConfigs(List<ChannelConfig> configs) {
        if (configs != null && !configs.isEmpty()) {
            this.channelConfigs = ChannelConfig.normalizeToCount(configs, getTier().getProcessorChannels());
            setChanged();
            sendData();
        }
    }

    public void remember(@NotNull AnalogSignalBroadcaster broadcaster) {
        if (!broadcasters.contains(broadcaster)) {
            broadcasters.add(broadcaster);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }

        long now = level.getGameTime();
        if (now % 20 == 0) {
            discoverAttachedHardware();
        }

        boolean canStream = isWorking() && hasActiveBroadcasterWithReceivers();
        for (AbstractAnalogDevice device : devices) {
            if (device.isRemoved()) {
                continue;
            }
            if (isWorking()) {
                device.update(level);
            }
            if (device instanceof AnalogCamera cam) {
                cam.setStreamingActive(canStream && cam.isWorking());
            }
        }

        // Fail-safe timeout: if no wireless input refreshed a Redstone Link channel recently, zero it
        Iterator<Map.Entry<Couple<RedstoneLinkNetworkHandler.Frequency>, RemoteLinkTransmitter>> it =
                transmitters.entrySet().iterator();
        while (it.hasNext()) {
            RemoteLinkTransmitter tx = it.next().getValue();
            if (!isWorking() || now - tx.lastUpdatedTick > LINK_TIMEOUT_TICKS) {
                if (tx.strength != 0) {
                    tx.strength = 0;
                    Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(level, tx);
                }
                if (!isWorking() || now - tx.lastUpdatedTick > LINK_TIMEOUT_TICKS * 4) {
                    tx.alive = false;
                    Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level, tx);
                    it.remove();
                }
            }
        }
    }

    private boolean hasActiveBroadcasterWithReceivers() {
        for (AnalogSignalBroadcaster b : broadcasters) {
            if (b != null && !b.isRemoved() && b.isWorking() && b.hasActiveReceivers()) {
                return true;
            }
        }
        return false;
    }

    private void discoverAttachedHardware() {
        if (level == null) {
            return;
        }
        broadcasters.removeIf(b -> b == null || b.isRemoved() || b.getLevel() != level);
        devices.clear();

        // Discover adjacent broadcasters
        for (Direction dir : Direction.values()) {
            BlockPos adjPos = worldPosition.relative(dir);
            if (!level.isLoaded(adjPos)) continue;
            BlockEntity be = level.getBlockEntity(adjPos);
            if (be instanceof AnalogSignalBroadcaster broadcaster) {
                remember(broadcaster);
            }
        }

        // Discover attached devices via adjacent blocks and PowerGrid copper wires
        for (AbstractAnalogDevice device : AnalogWireHelper.findAllConnected(level, worldPosition, AbstractAnalogDevice.class, WIRE_DISCOVERY_MAX_HOPS)) {
            if (!devices.contains(device)) {
                devices.add(device);
            }
        }
    }

    public AnalogSignalReciever findAdjacentOrWiredReceiver() {
        return AnalogWireHelper.findFirstConnected(level, worldPosition, AnalogSignalReciever.class, WIRE_DISCOVERY_MAX_HOPS);
    }

    /**
     * Remote side: receives a video strip from a wired/adjacent AnalogCamera and forwards to broadcasters.
     */
    public void onCameraStrip(VideoStripData strip) {
        if (level == null || level.isClientSide || !isWorking() || strip == null) {
            return;
        }
        if (broadcasters.isEmpty()) {
            discoverAttachedHardware();
        }
        for (AnalogSignalBroadcaster broadcaster : broadcasters) {
            if (broadcaster != null && !broadcaster.isRemoved() && broadcaster.isWorking()) {
                broadcaster.receiveData(strip);
            }
        }
    }

    /**
     * Remote side: receives control inputs from Broadcaster and drives Create Redstone Link transmitters.
     */
    public void applyRemoteInput(InputData input) {
        if (level == null || level.isClientSide || !isWorking() || input == null) {
            return;
        }
        long now = level.getGameTime();
        for (InputData.ChannelCommand cmd : input.getCommands()) {
            Couple<RedstoneLinkNetworkHandler.Frequency> key = toFrequencyCouple(cmd.freq1(), cmd.freq2());
            RemoteLinkTransmitter tx = transmitters.get(key);
            boolean created = false;
            if (tx == null) {
                tx = new RemoteLinkTransmitter(key);
                transmitters.put(key, tx);
                Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level, tx);
                created = true;
            }
            tx.lastUpdatedTick = now;
            if (created || tx.strength != cmd.strength()) {
                tx.strength = cmd.strength();
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(level, tx);
            }
        }
    }

    /**
     * Operator side: receives input from Monitor/Headset and forwards to adjacent Receiver (or Sender),
     * or broadcasts directly as a Redstone Link transmitter when used standalone.
     */
    public void receiveInputFromDevice(InputData input) {
        if (level == null || level.isClientSide || !isWorking() || input == null) {
            return;
        }
        AnalogSignalReciever receiver = findNeighborOrWired(AnalogSignalReciever.class);
        if (receiver != null && receiver.isWorking()) {
            receiver.forwardInputToSender(input);
            return;
        }
        AnalogSignalSender sender = findNeighborOrWired(AnalogSignalSender.class);
        if (sender != null && sender.isWorking()) {
            sender.sendInputToBroadcaster(worldPosition, input);
            return;
        }
        applyRemoteInput(input);
    }

    private <T extends BlockEntity> T findNeighborOrWired(Class<T> clazz) {
        return AnalogWireHelper.findFirstConnected(level, worldPosition, clazz, WIRE_DISCOVERY_MAX_HOPS);
    }

    private static Couple<RedstoneLinkNetworkHandler.Frequency> toFrequencyCouple(ResourceLocation f1, ResourceLocation f2) {
        Item item1 = BuiltInRegistries.ITEM.getOptional(f1).orElse(Items.AIR);
        Item item2 = BuiltInRegistries.ITEM.getOptional(f2).orElse(Items.AIR);
        return Couple.create(
                RedstoneLinkNetworkHandler.Frequency.of(new ItemStack(item1)),
                RedstoneLinkNetworkHandler.Frequency.of(new ItemStack(item2))
        );
    }

    @Override
    public void remove() {
        unregisterAllTransmitters();
        super.remove();
    }

    @Override
    public void invalidate() {
        unregisterAllTransmitters();
        super.invalidate();
    }

    @Override
    public void onBeforeSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        unregisterAllTransmitters();
        broadcasters.clear();
        devices.clear();
        FpvHeadsetItem.remapBoundStation(originLevel, oldPos, newPos);
    }

    @Override
    public void onAfterSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        broadcasters.clear();
        devices.clear();
        discoverAttachedHardware();
    }

    private void unregisterAllTransmitters() {
        if (level != null && !level.isClientSide) {
            for (RemoteLinkTransmitter tx : transmitters.values()) {
                tx.strength = 0;
                tx.alive = false;
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(level, tx);
                Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level, tx);
            }
        }
        transmitters.clear();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        ChannelConfig.writeNbt(tag, "ChannelConfigs", getChannelConfigs());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        channelConfigs = ChannelConfig.readNbt(tag, "ChannelConfigs", getTier().getProcessorChannels());
    }

    private class RemoteLinkTransmitter implements IRedstoneLinkable {
        private final Couple<RedstoneLinkNetworkHandler.Frequency> key;
        private int strength = 0;
        private boolean alive = true;
        private long lastUpdatedTick = 0;

        private RemoteLinkTransmitter(Couple<RedstoneLinkNetworkHandler.Frequency> key) {
            this.key = key;
        }

        @Override
        public int getTransmittedStrength() {
            return strength;
        }

        @Override
        public void setReceivedStrength(int power) {
        }

        @Override
        public boolean isListening() {
            return false;
        }

        @Override
        public boolean isAlive() {
            return alive && !isRemoved() && level != null;
        }

        @Override
        public Couple<RedstoneLinkNetworkHandler.Frequency> getNetworkKey() {
            return key;
        }

        @Override
        public BlockPos getLocation() {
            return worldPosition;
        }
    }
}
