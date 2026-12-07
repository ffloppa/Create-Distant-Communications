package kz.ffloppa.create_distant_communications.radio;

import kz.ffloppa.create_distant_communications.utils.DataRecieveType;
import net.minecraft.core.BlockPos;

public record AnalogPacketFrame(
        BlockPos sourcePos,
        BlockPos targetPos,
        int channel,
        DataRecieveType payloadType,
        int sequenceNumber,
        byte[] chunkBytes,
        int crc16,
        long sendTick,
        long arrivalTick,
        boolean isToBroadcaster
) {
}
