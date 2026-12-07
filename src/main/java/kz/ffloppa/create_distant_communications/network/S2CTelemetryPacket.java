package kz.ffloppa.create_distant_communications.network;

import kz.ffloppa.create_distant_communications.Create_distant_communications;
import kz.ffloppa.create_distant_communications.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record S2CTelemetryPacket(
        BlockPos receiverPos,
        boolean connected,
        int channel,
        float distance,
        float signalQuality,
        float rainLevel,
        float thunderLevel,
        float lightningFlash,
        int bytesPerSec,
        float packetLoss,
        byte[] channelConfigBytes
) implements CustomPacketPayload {

    public static final Type<S2CTelemetryPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Create_distant_communications.MODID, "telemetry_s2c"));

    public static final StreamCodec<FriendlyByteBuf, S2CTelemetryPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public S2CTelemetryPacket decode(FriendlyByteBuf buf) {
            BlockPos pos = buf.readBlockPos();
            boolean connected = buf.readBoolean();
            int channel = buf.readVarInt();
            float distance = buf.readFloat();
            float signalQuality = buf.readFloat();
            float rainLevel = buf.readFloat();
            float thunderLevel = buf.readFloat();
            float lightningFlash = buf.readFloat();
            int bytesPerSec = buf.readVarInt();
            float packetLoss = buf.readFloat();
            byte[] cfg = buf.readByteArray(2048);
            return new S2CTelemetryPacket(pos, connected, channel, distance, signalQuality,
                    rainLevel, thunderLevel, lightningFlash, bytesPerSec, packetLoss, cfg);
        }

        @Override
        public void encode(FriendlyByteBuf buf, S2CTelemetryPacket pkt) {
            buf.writeBlockPos(pkt.receiverPos());
            buf.writeBoolean(pkt.connected());
            buf.writeVarInt(pkt.channel());
            buf.writeFloat(pkt.distance());
            buf.writeFloat(pkt.signalQuality());
            buf.writeFloat(pkt.rainLevel());
            buf.writeFloat(pkt.thunderLevel());
            buf.writeFloat(pkt.lightningFlash());
            buf.writeVarInt(pkt.bytesPerSec());
            buf.writeFloat(pkt.packetLoss());
            buf.writeByteArray(pkt.channelConfigBytes());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(S2CTelemetryPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                ClientHooks.onTelemetryReceived(
                        packet.receiverPos(),
                        packet.connected(),
                        packet.channel(),
                        packet.distance(),
                        packet.signalQuality(),
                        packet.rainLevel(),
                        packet.thunderLevel(),
                        packet.lightningFlash(),
                        packet.bytesPerSec(),
                        packet.packetLoss(),
                        packet.channelConfigBytes()
                );
            }
        });
    }
}
