package kz.ffloppa.create_distant_communications.utils;

import net.minecraft.world.level.block.entity.BlockEntityType;

public interface DataReciever {
    BlockEntityType<?> getType();

    int getDataTotalSize();
}
