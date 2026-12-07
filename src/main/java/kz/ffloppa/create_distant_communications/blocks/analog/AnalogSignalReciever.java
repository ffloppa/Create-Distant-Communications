package kz.ffloppa.create_distant_communications.blocks.analog;

import kz.ffloppa.create_distant_communications.blocks.base.AnalogBEBehaivor;
import kz.ffloppa.create_distant_communications.blocks.base.AnalogTier;
import kz.ffloppa.create_distant_communications.compat.SableCompatHelper;
import kz.ffloppa.create_distant_communications.data.ChannelConfig;
import kz.ffloppa.create_distant_communications.data.InputData;
import kz.ffloppa.create_distant_communications.data.PingData;
import kz.ffloppa.create_distant_communications.data.VideoStripData;
import kz.ffloppa.create_distant_communications.items.FpvHeadsetItem;
import kz.ffloppa.create_distant_communications.network.S2CTelemetryPacket;
import kz.ffloppa.create_distant_communications.network.S2CVideoStripPacket;
import kz.ffloppa.create_distant_communications.radio.AnalogRadioNetwork;
import kz.ffloppa.create_distant_communications.radio.SignalMetrics;
import kz.ffloppa.create_distant_communications.utils.DataRecieveType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.patryk3211.powergrid.electricity.base.ElectricBehaviour;
import org.patryk3211.powergrid.electricity.wire.BaseWireEntity;
import org.patryk3211.powergrid.electricity.wire.BlockWireEndpoint;

import java.util.*;

public class AnalogSignalReciever extends AnalogBEBehaivor {
    public static final int MAX_CHANNELS = 16;
    private static final long BROADCASTER_TIMEOUT_TICKS = 100L;

    private int channel = 1;
    private final Map<BlockPos, Long> activeBroadcasters = new HashMap<>();
    private BlockPos primaryBroadcaster;
    private SignalMetrics latestMetrics = new SignalMetrics();

    // Rolling 1-second bandwidth and packet loss trackers
    private long windowStartTick = 0;
    private int windowBytes = 0;
    private int windowDelivered = 0;
    private int windowDropped = 0;
    private int currentBytesPerSec = 0;
    private float currentPacketLoss = 0f;

    public AnalogSignalReciever(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
    }

    public int getChannel() {
        return channel;
    }

    public void cycleChannel() {
        channel = (channel % MAX_CHANNELS) + 1;
        activeBroadcasters.clear();
        primaryBroadcaster = null;
        latestMetrics = new SignalMetrics();
        latestMetrics.setChannel(channel);
        setChanged();
        sendData();
    }

    public SignalMetrics getLatestMetrics() {
        return latestMetrics;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level != null && !level.isClientSide) {
            AnalogRadioNetwork.get(level).registerReceiver(this);
        }
    }

    @Override
    public void remove() {
        if (level != null && !level.isClientSide) {
            AnalogRadioNetwork.get(level).unregisterReceiver(worldPosition);
        }
        super.remove();
    }

    @Override
    public void invalidate() {
        if (level != null && !level.isClientSide) {
            AnalogRadioNetwork.get(level).unregisterReceiver(worldPosition);
        }
        super.invalidate();
    }

    @Override
    public void onBeforeSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        AnalogRadioNetwork.get(originLevel).unregisterReceiver(oldPos);
        FpvHeadsetItem.remapBoundStation(originLevel, oldPos, newPos);
        activeBroadcasters.clear();
        primaryBroadcaster = null;
    }

    @Override
    public void onAfterSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        AnalogRadioNetwork.get(resultingLevel).registerReceiver(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        AnalogRadioNetwork network = AnalogRadioNetwork.get(serverLevel);
        network.registerReceiver(this);

        long now = serverLevel.getGameTime();
        activeBroadcasters.entrySet().removeIf(e -> now - e.getValue() > BROADCASTER_TIMEOUT_TICKS);
        if (primaryBroadcaster != null && !activeBroadcasters.containsKey(primaryBroadcaster)) {
            primaryBroadcaster = activeBroadcasters.isEmpty() ? null : activeBroadcasters.keySet().iterator().next();
        }

        if (now - windowStartTick >= 20) {
            currentBytesPerSec = windowBytes;
            int total = windowDelivered + windowDropped;
            currentPacketLoss = total > 0 ? (float) windowDropped / (float) total : 0f;
            windowBytes = 0;
            windowDelivered = 0;
            windowDropped = 0;
            windowStartTick = now;
        }

        if (now % 5 == 0) {
            updateMetricsWeather(serverLevel, network);
            pushTelemetryToViewers(serverLevel);
        }
    }

    private void updateMetricsWeather(ServerLevel serverLevel, AnalogRadioNetwork network) {
        AnalogTier rxTier = getTier();
        float shielding = rxTier.getWeatherShielding();
        if (!isWorking() || primaryBroadcaster == null) {
            float rawRain = serverLevel.isRaining() ? Math.max(0.5f, serverLevel.getRainLevel(1.0f)) : serverLevel.getRainLevel(1.0f);
            float rawThunder = serverLevel.isThundering() ? Math.max(0.7f, serverLevel.getThunderLevel(1.0f)) : serverLevel.getThunderLevel(1.0f);
            latestMetrics = new SignalMetrics(
                    false,
                    channel,
                    0f,
                    0f,
                    rawRain * (1.0f - shielding),
                    rawThunder * (1.0f - shielding),
                    network.getLightningFlash() * (1.0f - shielding * 0.75f),
                    currentBytesPerSec,
                    currentPacketLoss
            );
        } else {
            AnalogTier txTier = AnalogTier.IRON;
            if (serverLevel.isLoaded(primaryBroadcaster)
                    && serverLevel.getBlockEntity(primaryBroadcaster) instanceof AnalogSignalBroadcaster b) {
                txTier = b.getTier();
            }
            SignalMetrics eval = network.evaluateChannel(
                    serverLevel,
                    primaryBroadcaster,
                    worldPosition,
                    channel,
                    txTier,
                    rxTier,
                    1.0f,
                    getPowerFactor()
            );
            eval.setBytesPerSecond(currentBytesPerSec);
            eval.setPacketLossRate(currentPacketLoss);
            latestMetrics = eval;
        }
    }

    public boolean acknowledge(AnalogSignalBroadcaster broadcaster) {
        if (!isWorking() || broadcaster == null || broadcaster.getChannel() != this.channel) {
            return false;
        }
        long now = level != null ? level.getGameTime() : 0L;
        activeBroadcasters.put(broadcaster.getBlockPos().immutable(), now);
        if (primaryBroadcaster == null) {
            primaryBroadcaster = broadcaster.getBlockPos().immutable();
        }
        return true;
    }

    public void onPingReceived(PingData ping, SignalMetrics metrics) {
        if (level == null || level.isClientSide || !isWorking() || ping == null) {
            return;
        }
        if (ping.getChannel() != this.channel) {
            return;
        }
        long now = level.getGameTime();
        BlockPos bPos = ping.getBroadcasterPos().immutable();
        activeBroadcasters.put(bPos, now);
        primaryBroadcaster = bPos;

        if (metrics != null) {
            latestMetrics = metrics.copy();
            latestMetrics.setBytesPerSecond(currentBytesPerSec);
            latestMetrics.setPacketLossRate(currentPacketLoss);
        }

        AnalogSignalSender sender = findNeighborBE(AnalogSignalSender.class);
        if (sender != null) {
            sender.setDestination(bPos, ping.getChannel());
        }
    }

    public void recordPacketResult(int bytes, boolean dropped, SignalMetrics metrics) {
        if (dropped) {
            windowDropped++;
        } else {
            windowDelivered++;
            windowBytes += bytes;
        }
        if (metrics != null) {
            latestMetrics = metrics.copy();
            latestMetrics.setBytesPerSecond(currentBytesPerSec);
            latestMetrics.setPacketLossRate(currentPacketLoss);
        }
    }

    public void onWirelessDataReceived(DataRecieveType type, byte[] data, SignalMetrics metrics) {
        if (!(level instanceof ServerLevel serverLevel) || !isWorking() || data == null) {
            return;
        }
        if (type == DataRecieveType.VIDEO_STRIP) {
            VideoStripData strip = VideoStripData.fromBytes(data);
            if (strip == null) {
                return;
            }
            forwardVideoToViewers(serverLevel, strip);
        }
    }

    public void forwardInputToSender(InputData input) {
        if (level == null || level.isClientSide || !isWorking() || input == null) {
            return;
        }
        AnalogSignalSender sender = findNeighborBE(AnalogSignalSender.class);
        if (sender != null && sender.isWorking()) {
            sender.sendInputToBroadcaster(worldPosition, input);
        }
    }

    private void forwardVideoToViewers(ServerLevel serverLevel, VideoStripData strip) {
        S2CVideoStripPacket packet = new S2CVideoStripPacket(
                worldPosition.immutable(),
                strip.getFrameId(),
                strip.getStripIndex(),
                strip.getTotalStrips(),
                strip.getPixels()
        );

        Set<ServerPlayer> recipients = collectRecipients(serverLevel);
        for (ServerPlayer player : recipients) {
            PacketDistributor.sendToPlayer(player, packet);
        }
    }

    private void pushTelemetryToViewers(ServerLevel serverLevel) {
        AnalogSignalProcessor processor = findAdjacentOrWiredProcessor();
        List<ChannelConfig> channels = processor != null ? processor.getChannelConfigs() : ChannelConfig.defaults();
        byte[] channelBytes = ChannelConfig.encodeList(channels);

        S2CTelemetryPacket packet = new S2CTelemetryPacket(
                worldPosition.immutable(),
                latestMetrics.isConnected(),
                channel,
                latestMetrics.getDistance(),
                latestMetrics.getSignalQuality(),
                latestMetrics.getRainLevel(),
                latestMetrics.getThunderLevel(),
                latestMetrics.getLightningFlash(),
                latestMetrics.getBytesPerSecond(),
                latestMetrics.getPacketLossRate(),
                channelBytes
        );

        Set<ServerPlayer> recipients = collectRecipients(serverLevel);
        for (ServerPlayer player : recipients) {
            PacketDistributor.sendToPlayer(player, packet);
        }
    }

    private Set<ServerPlayer> collectRecipients(ServerLevel serverLevel) {
        Set<ServerPlayer> recipients = new HashSet<>();
        BlockPos projectedPos = SableCompatHelper.projectBlockPosOutOfSubLevel(serverLevel, worldPosition);
        ChunkPos chunkPos = new ChunkPos(projectedPos);
        for (ServerPlayer player : serverLevel.getChunkSource().chunkMap.getPlayers(chunkPos, false)) {
            recipients.add(player);
        }
        boolean inSubLevel = SableCompatHelper.isInSubLevel(serverLevel, worldPosition);
        // Also send to nearby cockpit / SubLevel pilots (within 192m) and bound FPV headset wearers within range
        for (ServerPlayer player : serverLevel.players()) {
            if (recipients.contains(player)) {
                continue;
            }
            double distSqr = SableCompatHelper.distanceSquared(serverLevel, player.position(), Vec3.atCenterOf(worldPosition));
            if (inSubLevel && distSqr <= 192.0 * 192.0) {
                recipients.add(player);
                continue;
            }
            if (FpvHeadsetItem.isPlayerBoundToStation(player, serverLevel, worldPosition)) {
                double maxRange = getTier().getMaxRange();
                if (distSqr <= maxRange * maxRange) {
                    recipients.add(player);
                }
            }
        }
        return recipients;
    }

    public AnalogSignalProcessor findAdjacentOrWiredProcessor() {
        AnalogSignalProcessor adj = findNeighborBE(AnalogSignalProcessor.class);
        if (adj != null) {
            return adj;
        }
        if (level == null || electricBehaviour == null) {
            return null;
        }
        for (Set<BaseWireEntity> set : electricBehaviour.getConnections().values()) {
            for (BaseWireEntity wire : set) {
                if (wire == null || wire.isRemoved()) continue;
                BlockPos other = null;
                if (wire.getEndpoint1() instanceof BlockWireEndpoint ep1 && !ep1.getPos().equals(worldPosition)) {
                    other = ep1.getPos();
                } else if (wire.getEndpoint2() instanceof BlockWireEndpoint ep2 && !ep2.getPos().equals(worldPosition)) {
                    other = ep2.getPos();
                }
                if (other != null && level.isLoaded(other)) {
                    BlockEntity be = level.getBlockEntity(other);
                    if (be instanceof AnalogSignalProcessor proc) {
                        return proc;
                    }
                }
            }
        }
        return null;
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
