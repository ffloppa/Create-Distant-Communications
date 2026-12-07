package kz.ffloppa.create_distant_communications.radio;

import kz.ffloppa.create_distant_communications.AnalogVideo;
import kz.ffloppa.create_distant_communications.Create_distant_communications;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogSignalBroadcaster;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogSignalReciever;
import kz.ffloppa.create_distant_communications.blocks.base.AnalogTier;
import kz.ffloppa.create_distant_communications.compat.SableCompatHelper;
import kz.ffloppa.create_distant_communications.data.InputData;
import kz.ffloppa.create_distant_communications.data.PingData;
import kz.ffloppa.create_distant_communications.utils.DataRecieveType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = Create_distant_communications.MODID)
public class AnalogRadioNetwork {
    public static final double MAX_RANGE = 1200.0;

    private static final Map<Level, AnalogRadioNetwork> NETWORKS = new ConcurrentHashMap<>();

    private final Map<BlockPos, AnalogSignalBroadcaster> broadcasters = new ConcurrentHashMap<>();
    private final Map<BlockPos, AnalogSignalReciever> receivers = new ConcurrentHashMap<>();
    private final Queue<AnalogPacketFrame> inFlight = new ArrayDeque<>();
    private final Random random = new Random();
    private float levelLightningFlash = 0f;

    public static AnalogRadioNetwork get(Level level) {
        return NETWORKS.computeIfAbsent(level, l -> new AnalogRadioNetwork());
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            AnalogRadioNetwork net = NETWORKS.get(serverLevel);
            if (net != null) {
                net.tick(serverLevel);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            NETWORKS.remove(level);
        }
    }

    @SubscribeEvent
    public static void onLightningSpawn(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel serverLevel && event.getEntity() instanceof LightningBolt) {
            AnalogRadioNetwork net = NETWORKS.get(serverLevel);
            if (net != null) {
                net.levelLightningFlash = 1.0f;
            }
        }
    }

    public void registerBroadcaster(AnalogSignalBroadcaster broadcaster) {
        if (broadcaster != null) {
            broadcasters.put(broadcaster.getBlockPos().immutable(), broadcaster);
        }
    }

    public void unregisterBroadcaster(BlockPos pos) {
        if (pos != null) {
            broadcasters.remove(pos);
        }
    }

    public void registerReceiver(AnalogSignalReciever receiver) {
        if (receiver != null) {
            receivers.put(receiver.getBlockPos().immutable(), receiver);
        }
    }

    public void unregisterReceiver(BlockPos pos) {
        if (pos != null) {
            receivers.remove(pos);
        }
    }

    public List<AnalogSignalReciever> findReceiversInRange(Level level, AnalogSignalBroadcaster broadcaster) {
        return findReceiversInRange(level, broadcaster.getBlockPos(), broadcaster.getChannel(), broadcaster.getTier());
    }

    public List<AnalogSignalReciever> findReceiversInRange(Level level, BlockPos fromPos, int channel, AnalogTier txTier) {
        List<AnalogSignalReciever> result = new ArrayList<>();
        Iterator<Map.Entry<BlockPos, AnalogSignalReciever>> it = receivers.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, AnalogSignalReciever> entry = it.next();
            AnalogSignalReciever rx = entry.getValue();
            if (rx == null || rx.isRemoved() || rx.getLevel() != level) {
                it.remove();
                continue;
            }
            if (rx.getChannel() != channel || !rx.isWorking()) {
                continue;
            }
            double dist = computeDistance(level, fromPos, rx.getBlockPos());
            double effectiveMaxRange = AnalogTier.combineRange(txTier, rx.getTier());
            if (dist <= effectiveMaxRange) {
                result.add(rx);
            }
        }
        return result;
    }

    public void broadcastPing(ServerLevel level, AnalogSignalBroadcaster broadcaster, PingData ping) {
        if (broadcaster == null || !broadcaster.isWorking()) {
            return;
        }
        byte[] bytes = ping.toBytes();
        int crc = AnalogVideo.computeCrc16(bytes, 0, bytes.length);
        long now = level.getGameTime();
        for (AnalogSignalReciever rx : findReceiversInRange(level, broadcaster)) {
            deliverImmediate(level, new AnalogPacketFrame(
                    broadcaster.getBlockPos().immutable(),
                    rx.getBlockPos().immutable(),
                    broadcaster.getChannel(),
                    DataRecieveType.PING,
                    (int) (now & 0xFFFF),
                    bytes,
                    crc,
                    now,
                    now,
                    false
            ));
        }
    }

    public void enqueueTransmission(AnalogPacketFrame frame) {
        if (frame == null) {
            return;
        }
        // Prevent unbounded queue buildup under extreme load
        if (inFlight.size() < 4096) {
            inFlight.add(frame);
        }
    }

    public void deliverImmediate(ServerLevel level, AnalogPacketFrame frame) {
        if (level != null && frame != null) {
            deliverFrame(level, frame);
        }
    }

    public float getLightningFlash() {
        return levelLightningFlash;
    }

    public double computeDistance(Level level, BlockPos a, BlockPos b) {
        try {
            double sq = SableCompatHelper.distanceSquared(level, a, b);
            if (sq >= 0 && Double.isFinite(sq)) {
                return Math.sqrt(sq);
            }
        } catch (Throwable ignored) {
        }
        return a.getCenter().distanceTo(b.getCenter());
    }

    public SignalMetrics evaluateChannel(Level level, BlockPos from, BlockPos to, int channel,
                                        float txPowerFactor, float rxPowerFactor) {
        return evaluateChannel(level, from, to, channel, AnalogTier.IRON, AnalogTier.IRON, txPowerFactor, rxPowerFactor);
    }

    public SignalMetrics evaluateChannel(Level level, BlockPos from, BlockPos to, int channel,
                                        AnalogTier txTier, AnalogTier rxTier,
                                        float txPowerFactor, float rxPowerFactor) {
        double dist = computeDistance(level, from, to);
        double effectiveMaxRange = AnalogTier.combineRange(txTier, rxTier);
        float shielding = AnalogTier.combineWeatherShielding(txTier, rxTier);
        float obstacleMult = AnalogTier.combineObstacleMult(txTier, rxTier);
        float signalGain = AnalogTier.combineSignalGain(txTier, rxTier);

        float rawRain = level.getRainLevel(1.0f);
        float rawThunder = level.getThunderLevel(1.0f);
        if (level.isThundering()) {
            rawThunder = Math.max(rawThunder, 0.7f);
        }
        if (level.isRaining()) {
            rawRain = Math.max(rawRain, 0.5f);
        }

        float shieldedRain = rawRain * (1.0f - shielding);
        float shieldedThunder = rawThunder * (1.0f - shielding);
        float shieldedFlash = levelLightningFlash * (1.0f - shielding * 0.75f);

        if (dist > effectiveMaxRange) {
            return new SignalMetrics(false, channel, (float) dist, 0f,
                    shieldedRain, shieldedThunder, shieldedFlash, 0, 1.0f);
        }

        double ratio = dist / effectiveMaxRange;
        float distFactor = (float) Math.max(0.0, 1.0 - ratio * ratio);

        // Sample 10 intermediate blocks in world space (projected out of Sable SubLevels)
        float obstacleLoss = 0f;
        Vec3 start = SableCompatHelper.projectBlockCenterOutOfSubLevel(level, from);
        Vec3 end = SableCompatHelper.projectBlockCenterOutOfSubLevel(level, to);
        for (int i = 1; i <= 10; i++) {
            double t = i / 11.0;
            Vec3 sample = start.lerp(end, t);
            BlockPos samplePos = BlockPos.containing(sample);
            if (level.isLoaded(samplePos)) {
                BlockState state = level.getBlockState(samplePos);
                if (!state.isAir() && state.isSolidRender(level, samplePos)) {
                    if (state.is(Blocks.IRON_BLOCK) || state.is(Blocks.COPPER_BLOCK) || state.is(Blocks.OBSIDIAN)) {
                        obstacleLoss += 0.07f;
                    } else {
                        obstacleLoss += 0.035f;
                    }
                }
            }
        }
        obstacleLoss = Math.min(0.55f, obstacleLoss * obstacleMult);

        // Sky exposure in world space amplifies storm interference slightly
        BlockPos skyFrom = SableCompatHelper.projectBlockPosOutOfSubLevel(level, from).above();
        BlockPos skyTo = SableCompatHelper.projectBlockPosOutOfSubLevel(level, to).above();
        boolean openSky = level.canSeeSky(skyFrom) || level.canSeeSky(skyTo);
        float exposure = openSky ? 1.0f : 0.72f;
        float weatherLoss = Mth.clamp((shieldedRain * 0.28f + shieldedThunder * 0.38f) * exposure, 0f, 0.78f);

        float powerFactor = Mth.clamp(Math.min(txPowerFactor, rxPowerFactor), 0f, 1f);
        float rawQuality = distFactor * (1.0f - obstacleLoss) * (1.0f - weatherLoss) * powerFactor;
        float quality = Mth.clamp(rawQuality * signalGain, 0f, Math.min(1.0f, signalGain));
        if (shieldedFlash > 0.1f) {
            quality = Mth.clamp(quality * (1.0f - 0.5f * shieldedFlash), 0f, 1f);
        }

        return new SignalMetrics(quality > 0.02f, channel, (float) dist, quality,
                shieldedRain, shieldedThunder, shieldedFlash, 0, 0f);
    }

    private void tick(ServerLevel level) {
        long gameTime = level.getGameTime();

        float thunder = level.getThunderLevel(1.0f);
        if (level.isThundering()) {
            thunder = Math.max(thunder, 0.65f);
        }
        if (thunder > 0.2f && random.nextFloat() < 0.04f * thunder) {
            levelLightningFlash = 1.0f;
        } else {
            levelLightningFlash = Math.max(0f, levelLightningFlash - 0.12f);
        }

        while (!inFlight.isEmpty() && inFlight.peek().arrivalTick() <= gameTime) {
            AnalogPacketFrame frame = inFlight.poll();
            deliverFrame(level, frame);
        }
    }

    private void deliverFrame(ServerLevel level, AnalogPacketFrame frame) {
        if (frame.isToBroadcaster()) {
            AnalogSignalBroadcaster target = broadcasters.get(frame.targetPos());
            AnalogSignalReciever source = receivers.get(frame.sourcePos());
            if (target == null || target.isRemoved() || !target.isWorking()) {
                return;
            }
            if (target.getChannel() != frame.channel()) {
                return;
            }
            float rxPower = source != null ? source.getPowerFactor() : 1.0f;
            AnalogTier rxTier = source != null ? source.getTier() : AnalogTier.IRON;
            SignalMetrics metrics = evaluateChannel(level, frame.sourcePos(), frame.targetPos(),
                    frame.channel(), rxTier, target.getTier(), rxPower, target.getPowerFactor());
            if (!metrics.isConnected()) {
                return;
            }
            if (frame.payloadType() == DataRecieveType.INPUT) {
                int checkCrc = AnalogVideo.computeCrc16(frame.chunkBytes(), 0, frame.chunkBytes().length);
                if (checkCrc != frame.crc16()) {
                    return;
                }
                InputData input = InputData.fromBytes(frame.chunkBytes());
                if (input != null) {
                    target.receiveWirelessInput(input, metrics);
                }
            }
            return;
        }

        AnalogSignalReciever target = receivers.get(frame.targetPos());
        AnalogSignalBroadcaster source = broadcasters.get(frame.sourcePos());
        if (target == null || target.isRemoved() || !target.isWorking()) {
            return;
        }
        if (target.getChannel() != frame.channel()) {
            return;
        }
        float txPower = source != null ? source.getPowerFactor() : 1.0f;
        AnalogTier txTier = source != null ? source.getTier() : AnalogTier.IRON;
        SignalMetrics metrics = evaluateChannel(level, frame.sourcePos(), frame.targetPos(),
                frame.channel(), txTier, target.getTier(), txPower, target.getPowerFactor());

        if (!metrics.isConnected()) {
            target.recordPacketResult(0, true, metrics);
            return;
        }

        byte[] payload = frame.chunkBytes();
        if (frame.payloadType() == DataRecieveType.PING) {
            PingData ping = PingData.fromBytes(payload);
            if (ping != null) {
                target.onPingReceived(ping, metrics);
            }
            return;
        }

        if (frame.payloadType() == DataRecieveType.VIDEO_STRIP) {
            target.recordPacketResult(payload.length, false, metrics);
            target.onWirelessDataReceived(DataRecieveType.VIDEO_STRIP, payload, metrics);
        } else {
            int checkCrc = AnalogVideo.computeCrc16(payload, 0, payload.length);
            if (checkCrc != frame.crc16()) {
                target.recordPacketResult(0, true, metrics);
                return;
            }
            target.recordPacketResult(payload.length, false, metrics);
            target.onWirelessDataReceived(frame.payloadType(), payload, metrics);
        }
    }

    private float computeDropChance(SignalMetrics metrics, DataRecieveType type) {
        return metrics.isConnected() ? 0f : 1f;
    }
}
