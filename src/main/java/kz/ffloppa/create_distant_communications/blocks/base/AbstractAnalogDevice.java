package kz.ffloppa.create_distant_communications.blocks.base;

import kz.ffloppa.create_distant_communications.data.DataType;
import kz.ffloppa.create_distant_communications.data.VideoStripData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public class AbstractAnalogDevice extends AnalogBEBehaivor {
    public UUID deviceId;

    public AbstractAnalogDevice(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
        this.deviceId = UUID.randomUUID();
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public void update(Level level) {
    }

    public void updateClient(Level level) {
    }

    public void onStripCaptured(VideoStripData strip) {
    }

    public DataType getDataType() {
        return null;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (deviceId != null) {
            tag.putUUID("DeviceId", deviceId);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.hasUUID("DeviceId")) {
            deviceId = tag.getUUID("DeviceId");
        }
    }
}
