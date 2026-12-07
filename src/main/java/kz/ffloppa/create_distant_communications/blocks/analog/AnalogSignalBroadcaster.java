package kz.ffloppa.create_distant_communications.blocks.analog;

import kz.ffloppa.create_distant_communications.blocks.base.AnalogBEBehaivor;
import kz.ffloppa.create_distant_communications.data.DataType;
import kz.ffloppa.create_distant_communications.data.InputData;
import kz.ffloppa.create_distant_communications.data.PingData;
import kz.ffloppa.create_distant_communications.radio.AnalogRadioNetwork;
import kz.ffloppa.create_distant_communications.radio.SignalMetrics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.*;

public class AnalogSignalBroadcaster extends AnalogBEBehaivor {
    public static final int MAX_CHANNELS = 16;
    private static final long RECEIVER_TIMEOUT_TICKS = 100L;

    private int channel = 1;
    private final Map<BlockPos, Long> activeReceivers = new HashMap<>();

    public AnalogSignalBroadcaster(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
    }

    public int getChannel() {
        return channel;
    }

    public void cycleChannel() {
        channel = (channel % MAX_CHANNELS) + 1;
        setChanged();
        sendData();
    }

    public boolean hasActiveReceivers() {
        return !activeReceivers.isEmpty();
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level != null && !level.isClientSide) {
            AnalogRadioNetwork.get(level).registerBroadcaster(this);
        }
    }

    @Override
    public void remove() {
        if (level != null && !level.isClientSide) {
            AnalogRadioNetwork.get(level).unregisterBroadcaster(worldPosition);
        }
        super.remove();
    }

    @Override
    public void invalidate() {
        if (level != null && !level.isClientSide) {
            AnalogRadioNetwork.get(level).unregisterBroadcaster(worldPosition);
        }
        super.invalidate();
    }

    @Override
    public void onBeforeSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        AnalogRadioNetwork.get(originLevel).unregisterBroadcaster(oldPos);
        activeReceivers.clear();
    }

    @Override
    public void onAfterSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        AnalogRadioNetwork.get(resultingLevel).registerBroadcaster(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        AnalogRadioNetwork network = AnalogRadioNetwork.get(serverLevel);
        network.registerBroadcaster(this);

        long now = serverLevel.getGameTime();
        activeReceivers.entrySet().removeIf(e -> now - e.getValue() > RECEIVER_TIMEOUT_TICKS);

        if (isWorking() && now % 20 == 0) {
            List<AnalogSignalReciever> discovered = network.findReceiversInRange(serverLevel, this);
            for (AnalogSignalReciever rx : discovered) {
                activeReceivers.put(rx.getBlockPos().immutable(), now);
            }

            PingData ping = new PingData(
                    worldPosition.immutable(),
                    channel,
                    serverLevel.getRainLevel(1.0f),
                    serverLevel.getThunderLevel(1.0f),
                    now
            );
            network.broadcastPing(serverLevel, this, ping);

            // Keep adjacent processor aware of this broadcaster
            AnalogSignalProcessor processor = findAdjacentProcessor();
            if (processor != null) {
                processor.remember(this);
            }
        }
    }

    public void receiveWirelessInput(InputData input, SignalMetrics metrics) {
        if (level == null || level.isClientSide || !isWorking() || input == null) {
            return;
        }
        AnalogSignalProcessor processor = findAdjacentProcessor();
        if (processor != null) {
            processor.remember(this);
            processor.applyRemoteInput(input);
        }
    }

    public void receiveData(DataType data) {
        if (level == null || level.isClientSide || !isWorking() || data == null) {
            return;
        }
        AnalogSignalSender sender = findAdjacentSender();
        if (sender == null || !sender.isWorking()) {
            return;
        }
        long now = level.getGameTime();
        for (Map.Entry<BlockPos, Long> entry : activeReceivers.entrySet()) {
            if (now - entry.getValue() <= RECEIVER_TIMEOUT_TICKS) {
                if (level.isLoaded(entry.getKey()) && level.getBlockEntity(entry.getKey()) instanceof AnalogSignalReciever rx) {
                    if (rx.isWorking() && rx.getChannel() == this.channel) {
                        sender.send(rx, data, this.worldPosition, this.channel);
                    }
                }
            }
        }
    }

    private AnalogSignalProcessor findAdjacentProcessor() {
        return findNeighborBE(AnalogSignalProcessor.class);
    }

    private AnalogSignalSender findAdjacentSender() {
        return findNeighborBE(AnalogSignalSender.class);
    }

    private <T extends BlockEntity> T findNeighborBE(Class<T> clazz) {
        if (level == null) {
            return null;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
            Direction.Axis axis = state.getValue(BlockStateProperties.HORIZONTAL_AXIS);
            for (Direction dir : new Direction[]{
                    Direction.get(Direction.AxisDirection.POSITIVE, axis),
                    Direction.get(Direction.AxisDirection.NEGATIVE, axis)
            }) {
                BlockPos pos = worldPosition.relative(dir);
                if (level.isLoaded(pos)) {
                    BlockEntity be = level.getBlockEntity(pos);
                    if (clazz.isInstance(be)) {
                        return clazz.cast(be);
                    }
                }
            }
        }
        for (Direction dir : Direction.values()) {
            BlockPos pos = worldPosition.relative(dir);
            if (level.isLoaded(pos)) {
                BlockEntity be = level.getBlockEntity(pos);
                if (clazz.isInstance(be)) {
                    return clazz.cast(be);
                }
            }
        }
        return null;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Channel", channel);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("Channel")) {
            channel = Math.max(1, Math.min(MAX_CHANNELS, tag.getInt("Channel")));
        }
    }
}
