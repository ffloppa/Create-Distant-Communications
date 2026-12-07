package kz.ffloppa.create_distant_communications.network;

import kz.ffloppa.create_distant_communications.Create_distant_communications;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = Create_distant_communications.MODID)
public class PackageManager {
    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1.0.0");

        registrar.playToServer(
                C2SStartTransmissionData.TYPE,
                C2SStartTransmissionData.STREAM_CODEC,
                C2SStartTransmissionData::handle
        );
        registrar.playToServer(
                C2SOperatorInputPacket.TYPE,
                C2SOperatorInputPacket.STREAM_CODEC,
                C2SOperatorInputPacket::handle
        );
        registrar.playToServer(
                C2SUpdateChannelsPacket.TYPE,
                C2SUpdateChannelsPacket.STREAM_CODEC,
                C2SUpdateChannelsPacket::handle
        );
        registrar.playToClient(
                S2CVideoStripPacket.TYPE,
                S2CVideoStripPacket.STREAM_CODEC,
                S2CVideoStripPacket::handle
        );
        registrar.playToClient(
                S2CTelemetryPacket.TYPE,
                S2CTelemetryPacket.STREAM_CODEC,
                S2CTelemetryPacket::handle
        );
    }
}
