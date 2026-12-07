package kz.ffloppa.create_distant_communications.network;

import kz.ffloppa.create_distant_communications.Create_distant_communications;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogMonitor;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogSignalProcessor;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogSignalReciever;
import kz.ffloppa.create_distant_communications.compat.SableCompatHelper;
import kz.ffloppa.create_distant_communications.data.ChannelConfig;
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

import java.util.List;

public record C2SUpdateChannelsPacket(BlockPos stationPos, byte[] channelConfigBytes) implements CustomPacketPayload {
    public static final Type<C2SUpdateChannelsPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Create_distant_communications.MODID, "update_channels"));

    public static final StreamCodec<FriendlyByteBuf, C2SUpdateChannelsPacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, C2SUpdateChannelsPacket::stationPos,
            ByteBufCodecs.byteArray(2048), C2SUpdateChannelsPacket::channelConfigBytes,
            C2SUpdateChannelsPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SUpdateChannelsPacket packet, IPayloadContext context) {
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
            List<ChannelConfig> configs = ChannelConfig.decodeList(packet.channelConfigBytes());
            BlockEntity be = level.getBlockEntity(pos);
            AnalogSignalProcessor processor = null;
            if (be instanceof AnalogSignalProcessor proc) {
                processor = proc;
            } else if (be instanceof AnalogSignalReciever rx) {
                processor = rx.findAdjacentOrWiredProcessor();
            } else if (be instanceof AnalogMonitor monitor && monitor.getLinkedProcessorPos() != null) {
                if (level.getBlockEntity(monitor.getLinkedProcessorPos()) instanceof AnalogSignalProcessor proc) {
                    processor = proc;
                }
            }
            if (processor != null) {
                processor.setChannelConfigs(configs);
            }
        });
    }
}
