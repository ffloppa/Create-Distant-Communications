package kz.ffloppa.create_distant_communications.network;

import kz.ffloppa.create_distant_communications.Create_distant_communications;
import kz.ffloppa.create_distant_communications.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record S2CVideoStripPacket(
        BlockPos receiverPos,
        int frameId,
        int stripIndex,
        int totalStrips,
        byte[] stripData
) implements CustomPacketPayload {

    public static final Type<S2CVideoStripPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Create_distant_communications.MODID, "video_strip_s2c"));

    public static final StreamCodec<FriendlyByteBuf, S2CVideoStripPacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, S2CVideoStripPacket::receiverPos,
            ByteBufCodecs.VAR_INT, S2CVideoStripPacket::frameId,
            ByteBufCodecs.VAR_INT, S2CVideoStripPacket::stripIndex,
            ByteBufCodecs.VAR_INT, S2CVideoStripPacket::totalStrips,
            ByteBufCodecs.byteArray(2048), S2CVideoStripPacket::stripData,
            S2CVideoStripPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(S2CVideoStripPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                ClientHooks.onVideoStripReceived(
                        packet.receiverPos(),
                        packet.frameId(),
                        packet.stripIndex(),
                        packet.totalStrips(),
                        packet.stripData()
                );
            }
        });
    }
}
