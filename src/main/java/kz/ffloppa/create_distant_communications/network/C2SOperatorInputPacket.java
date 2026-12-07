package kz.ffloppa.create_distant_communications.network;

import kz.ffloppa.create_distant_communications.Create_distant_communications;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogMonitor;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogSignalProcessor;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogSignalReciever;
import kz.ffloppa.create_distant_communications.compat.SableCompatHelper;
import kz.ffloppa.create_distant_communications.data.InputData;
import kz.ffloppa.create_distant_communications.radio.AnalogRadioNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record C2SOperatorInputPacket(BlockPos stationPos, byte[] inputBytes) implements CustomPacketPayload {
    public static final Type<C2SOperatorInputPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Create_distant_communications.MODID, "operator_input"));

    public static final StreamCodec<FriendlyByteBuf, C2SOperatorInputPacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, C2SOperatorInputPacket::stationPos,
            ByteBufCodecs.byteArray(512), C2SOperatorInputPacket::inputBytes,
            C2SOperatorInputPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SOperatorInputPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            Level level = player.level();
            BlockPos pos = packet.stationPos();
            if (!level.isLoaded(pos)) {
                return;
            }
            if (SableCompatHelper.distanceSquared(level, player.position(), pos.getCenter()) > AnalogRadioNetwork.MAX_RANGE * AnalogRadioNetwork.MAX_RANGE) {
                return;
            }
            InputData input = InputData.fromBytes(packet.inputBytes());
            if (input == null) {
                return;
            }

            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof AnalogSignalProcessor proc) {
                proc.receiveInputFromDevice(input);
            } else if (be instanceof AnalogSignalReciever rx) {
                AnalogSignalProcessor proc = rx.findAdjacentOrWiredProcessor();
                if (proc != null && proc.isWorking()) {
                    proc.receiveInputFromDevice(input);
                } else {
                    rx.forwardInputToSender(input);
                }
            } else if (be instanceof AnalogMonitor monitor) {
                if (monitor.getLinkedProcessorPos() != null && level.getBlockEntity(monitor.getLinkedProcessorPos()) instanceof AnalogSignalProcessor proc) {
                    proc.receiveInputFromDevice(input);
                } else if (monitor.getLinkedReceiverPos() != null && level.getBlockEntity(monitor.getLinkedReceiverPos()) instanceof AnalogSignalReciever rx) {
                    rx.forwardInputToSender(input);
                }
            }
        });
    }
}
