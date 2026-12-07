package kz.ffloppa.create_distant_communications.network;

import kz.ffloppa.create_distant_communications.Create_distant_communications;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogCamera;
import kz.ffloppa.create_distant_communications.data.VideoStripData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record C2SStartTransmissionData(
        BlockPos cameraPos,
        int frameId,
        int stripIndex,
        int totalStrips,
        byte[] stripData
) implements CustomPacketPayload {

    public static final Type<C2SStartTransmissionData> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Create_distant_communications.MODID, "analog_video_data"));

    public static final StreamCodec<FriendlyByteBuf, C2SStartTransmissionData> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, C2SStartTransmissionData::cameraPos,
            ByteBufCodecs.VAR_INT, C2SStartTransmissionData::frameId,
            ByteBufCodecs.VAR_INT, C2SStartTransmissionData::stripIndex,
            ByteBufCodecs.VAR_INT, C2SStartTransmissionData::totalStrips,
            ByteBufCodecs.byteArray(2048), C2SStartTransmissionData::stripData,
            C2SStartTransmissionData::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SStartTransmissionData packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            Level level = player.level();
            BlockPos pos = packet.cameraPos();
            if (!level.isLoaded(pos)) {
                return;
            }
            if (packet.stripIndex() < 0 || packet.stripIndex() >= packet.totalStrips() || packet.totalStrips() <= 0) {
                return;
            }
            if (level.getBlockEntity(pos) instanceof AnalogCamera camera && camera.isWorking()) {
                VideoStripData strip = new VideoStripData(
                        packet.frameId(),
                        packet.stripIndex(),
                        packet.totalStrips(),
                        packet.stripData()
                );
                camera.handleClientStrip(strip);
            }
        });
    }
}
