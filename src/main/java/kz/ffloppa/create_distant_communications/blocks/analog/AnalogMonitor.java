package kz.ffloppa.create_distant_communications.blocks.analog;

import kz.ffloppa.create_distant_communications.blocks.base.AnalogBEBehaivor;
import kz.ffloppa.create_distant_communications.items.FpvHeadsetItem;
import kz.ffloppa.create_distant_communications.utils.AnalogWireHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class AnalogMonitor extends AnalogBEBehaivor {
    @Nullable
    private BlockPos linkedReceiverPos;
    @Nullable
    private BlockPos linkedProcessorPos;

    public AnalogMonitor(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
    }

    @Nullable
    public BlockPos getLinkedReceiverPos() {
        return linkedReceiverPos;
    }

    @Nullable
    public BlockPos getLinkedProcessorPos() {
        return linkedProcessorPos;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }
        if (linkedReceiverPos == null || level.getGameTime() % 20 == 0) {
            AnalogSignalReciever rx = AnalogWireHelper.findFirstConnected(level, worldPosition, AnalogSignalReciever.class, 3);
            AnalogSignalProcessor proc = AnalogWireHelper.findFirstConnected(level, worldPosition, AnalogSignalProcessor.class, 3);
            if (rx == null && proc != null) {
                rx = proc.findAdjacentOrWiredReceiver();
            }

            BlockPos newRxPos = rx != null ? rx.getBlockPos().immutable() : null;
            BlockPos newProcPos = proc != null ? proc.getBlockPos().immutable() : null;
            if (!Objects.equals(newRxPos, linkedReceiverPos) || !Objects.equals(newProcPos, linkedProcessorPos)) {
                linkedReceiverPos = newRxPos;
                linkedProcessorPos = newProcPos;
                setChanged();
                sendData();
            }
        }
    }

    @Override
    public void onBeforeSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        FpvHeadsetItem.remapBoundStation(originLevel, oldPos, newPos);
    }

    @Override
    public void onAfterSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        linkedReceiverPos = null;
        linkedProcessorPos = null;
        setChanged();
        sendData();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (linkedReceiverPos != null) {
            tag.putLong("LinkedReceiver", linkedReceiverPos.asLong());
        }
        if (linkedProcessorPos != null) {
            tag.putLong("LinkedProcessor", linkedProcessorPos.asLong());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        linkedReceiverPos = tag.contains("LinkedReceiver") ? BlockPos.of(tag.getLong("LinkedReceiver")) : null;
        linkedProcessorPos = tag.contains("LinkedProcessor") ? BlockPos.of(tag.getLong("LinkedProcessor")) : null;
    }
}
