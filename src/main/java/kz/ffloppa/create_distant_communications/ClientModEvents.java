package kz.ffloppa.create_distant_communications;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import kz.ffloppa.create_distant_communications.blocks.BlocksRegister;
import kz.ffloppa.create_distant_communications.client.AnalogMonitorRenderer;
import kz.ffloppa.create_distant_communications.client.AnalogShaders;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;

import static kz.ffloppa.create_distant_communications.entities.EntitiesRegister.INVISIBLE_CAMERA;

@EventBusSubscriber(modid = Create_distant_communications.MODID, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(INVISIBLE_CAMERA.get(), NoopRenderer::new);
        event.registerBlockEntityRenderer(BlocksRegister.ANALOG_MONITOR_BE.get(), AnalogMonitorRenderer::new);
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(Create_distant_communications.MODID, "analog_interference"),
                        DefaultVertexFormat.POSITION_TEX_COLOR
                ),
                shader -> AnalogShaders.analogInterference = shader
        );
    }
}
