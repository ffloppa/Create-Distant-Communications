package kz.ffloppa.create_distant_communications.blocks.analog;

import kz.ffloppa.create_distant_communications.AnalogVideo;
import kz.ffloppa.create_distant_communications.blocks.base.AnalogBEBehaivor;
import kz.ffloppa.create_distant_communications.data.DataType;
import kz.ffloppa.create_distant_communications.data.InputData;
import kz.ffloppa.create_distant_communications.radio.AnalogPacketFrame;
import kz.ffloppa.create_distant_communications.radio.AnalogRadioNetwork;
import kz.ffloppa.create_distant_communications.utils.DataRecieveType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Queue;

public class AnalogSignalSender extends AnalogBEBehaivor {
    private static final int MAX_QUEUE_CHUNKS = 256;

    private record QueuedTx(
            BlockPos sourcePos,
            BlockPos targetPos,
            int channel,
            DataRecieveType type,
            int seq,
            byte[] chunk,
            boolean isToBroadcaster
    ) {
    }

    private final Queue<QueuedTx> txQueue = new ArrayDeque<>();
    private int sequenceCounter = 0;

    // Operator-side discovered broadcaster target (provided by adjacent AnalogSignalReciever)
    private BlockPos destinationBroadcasterPos;
    private int destinationChannel = 1;
    private long destinationLastSeenTick = 0;

    public AnalogSignalSender(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
    }

    @Override
    public void onBeforeSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        txQueue.clear();
        destinationBroadcasterPos = null;
    }

    @Override
    public void onAfterSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        txQueue.clear();
        destinationBroadcasterPos = null;
    }

    public void setDestination(BlockPos broadcasterPos, int channel) {
        if (broadcasterPos == null) {
            return;
        }
        this.destinationBroadcasterPos = broadcasterPos.immutable();
        this.destinationChannel = channel;
        if (level != null) {
            this.destinationLastSeenTick = level.getGameTime();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel serverLevel) || !isWorking()) {
            return;
        }

        int byteBudget = Math.max(512, (int) (getTier().getSenderBytesPerTick() * Math.max(0.25f, getPowerFactor())));
        int sentBytes = 0;
        long now = serverLevel.getGameTime();
        AnalogRadioNetwork network = AnalogRadioNetwork.get(serverLevel);

        while (!txQueue.isEmpty() && sentBytes < byteBudget) {
            QueuedTx tx = txQueue.peek();
            int len = tx.chunk().length;
            if (sentBytes > 0 && sentBytes + len > byteBudget) {
                break;
            }
            txQueue.poll();
            sentBytes += len;

            double dist = network.computeDistance(serverLevel, tx.sourcePos(), tx.targetPos());
            long delay = dist > getTier().getMaxRange() * 0.5 ? 1L : 0L;
            int crc = AnalogVideo.computeCrc16(tx.chunk(), 0, tx.chunk().length);

            AnalogPacketFrame frame = new AnalogPacketFrame(
                    tx.sourcePos(),
                    tx.targetPos(),
                    tx.channel(),
                    tx.type(),
                    tx.seq(),
                    tx.chunk(),
                    crc,
                    now,
                    now + delay,
                    tx.isToBroadcaster()
            );
            if (delay == 0L) {
                network.deliverImmediate(serverLevel, frame);
            } else {
                network.enqueueTransmission(frame);
            }
        }
    }

    /**
     * Remote side: sends data from a broadcaster toward a receiver.
     */
    public void send(AnalogSignalReciever receiver, DataType data, BlockPos broadcasterPos, int channel) {
        if (level == null || level.isClientSide || !isWorking() || receiver == null || data == null) {
            return;
        }
        enqueueData(broadcasterPos.immutable(), receiver.getBlockPos().immutable(), channel, data, false);
    }

    /**
     * Compatibility overload.
     */
    public void send(AnalogSignalReciever receiver, DataType data) {
        if (receiver != null) {
            send(receiver, data, worldPosition, receiver.getChannel());
        }
    }

    /**
     * Operator side: sends control input immediately to the discovered remote broadcaster.
     */
    public void sendInputToBroadcaster(BlockPos operatorReceiverPos, InputData input) {
        if (!(level instanceof ServerLevel serverLevel) || !isWorking() || input == null) {
            return;
        }
        if (destinationBroadcasterPos == null || serverLevel.getGameTime() - destinationLastSeenTick > 200L) {
            return;
        }
        byte[] bytes = input.getBytes();
        if (bytes == null || bytes.length == 0) {
            return;
        }
        BlockPos src = operatorReceiverPos != null ? operatorReceiverPos.immutable() : worldPosition.immutable();
        long now = serverLevel.getGameTime();
        int crc = AnalogVideo.computeCrc16(bytes, 0, bytes.length);
        AnalogRadioNetwork.get(serverLevel).deliverImmediate(serverLevel, new AnalogPacketFrame(
                src,
                destinationBroadcasterPos,
                destinationChannel,
                DataRecieveType.INPUT,
                sequenceCounter++,
                bytes,
                crc,
                now,
                now,
                true
        ));
    }

    private void enqueueData(BlockPos sourcePos, BlockPos targetPos, int channel, DataType data, boolean isToBroadcaster) {
        byte[] bytes = data.getBytes();
        if (bytes == null || bytes.length == 0) {
            return;
        }
        DataRecieveType type = data.getType();
        int maxChunk = Math.max(32, type.getCapacity());

        if (bytes.length <= maxChunk) {
            offerQueuedTx(new QueuedTx(sourcePos, targetPos, channel, type, sequenceCounter++, bytes, isToBroadcaster));
        } else {
            for (int offset = 0; offset < bytes.length; offset += maxChunk) {
                int end = Math.min(bytes.length, offset + maxChunk);
                byte[] slice = Arrays.copyOfRange(bytes, offset, end);
                offerQueuedTx(new QueuedTx(sourcePos, targetPos, channel, type, sequenceCounter++, slice, isToBroadcaster));
            }
        }
    }

    private void offerQueuedTx(QueuedTx tx) {
        if (txQueue.size() >= MAX_QUEUE_CHUNKS) {
            // Drop oldest queued video frame when congested rather than stalling live controls
            if (!tx.isToBroadcaster()) {
                return;
            }
            txQueue.poll();
        }
        txQueue.add(tx);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (destinationBroadcasterPos != null) {
            tag.putLong("DestBroadcaster", destinationBroadcasterPos.asLong());
            tag.putInt("DestChannel", destinationChannel);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("DestBroadcaster")) {
            destinationBroadcasterPos = BlockPos.of(tag.getLong("DestBroadcaster"));
            destinationChannel = tag.getInt("DestChannel");
        }
    }
}
