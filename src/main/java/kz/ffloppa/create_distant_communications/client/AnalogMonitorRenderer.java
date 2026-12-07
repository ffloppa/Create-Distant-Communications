package kz.ffloppa.create_distant_communications.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogMonitor;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogMonitorBlock;
import kz.ffloppa.create_distant_communications.blocks.base.AnalogTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AnalogMonitorRenderer extends SafeBlockEntityRenderer<AnalogMonitor> {
    private static final Map<String, RenderType> SCREEN_RENDER_TYPES = new ConcurrentHashMap<>();

    public AnalogMonitorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(AnalogMonitor be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (!be.isWorking()) {
            return;
        }
        BlockPos rxPos = be.getLinkedReceiverPos() != null ? be.getLinkedReceiverPos() : be.getBlockPos();
        ClientVideoFrameCache.VideoFeed feed = ClientVideoFrameCache.getOrCreateFeed(rxPos);
        RenderType renderType = getOrCreateRenderType(feed, be.getTier());

        Direction facing = be.getBlockState().hasProperty(AnalogMonitorBlock.HORIZONTAL_FACING)
                ? be.getBlockState().getValue(AnalogMonitorBlock.HORIZONTAL_FACING)
                : Direction.NORTH;

        ms.pushPose();
        float yRot = switch (facing) {
            case NORTH -> 0f;
            case SOUTH -> (float) Math.PI;
            case WEST -> (float) (Math.PI * 0.5);
            case EAST -> (float) (-Math.PI * 0.5);
            default -> 0f;
        };
        ms.rotateAround(new Quaternionf().rotateY(yRot), 0.5f, 0.5f, 0.5f);

        Matrix4f m4 = ms.last().pose();
        VertexConsumer consumer = buffer.getBuffer(renderType);

        float minX = 2.0f / 16.0f;
        float maxX = 14.0f / 16.0f;
        float minY = 3.0f / 16.0f;
        float maxY = 13.0f / 16.0f;
        float z = -0.002f;

        // Facing NORTH (-Z): counter-clockwise winding when looking from -Z toward +Z
        consumer.addVertex(m4, maxX, minY, z).setUv(0f, 1f).setColor(255, 255, 255, 255);
        consumer.addVertex(m4, minX, minY, z).setUv(1f, 1f).setColor(255, 255, 255, 255);
        consumer.addVertex(m4, minX, maxY, z).setUv(1f, 0f).setColor(255, 255, 255, 255);
        consumer.addVertex(m4, maxX, maxY, z).setUv(0f, 0f).setColor(255, 255, 255, 255);

        ms.popPose();
    }

    public static void clearCache() {
        SCREEN_RENDER_TYPES.clear();
    }

    private static RenderType getOrCreateRenderType(ClientVideoFrameCache.VideoFeed feed, AnalogTier monitorTier) {
        ResourceLocation tex = feed.getTextureLocation();
        String cacheKey = tex.toString() + "_" + monitorTier.name();
        return SCREEN_RENDER_TYPES.computeIfAbsent(cacheKey, key -> {
            RenderStateShard.ShaderStateShard shaderShard = new RenderStateShard.ShaderStateShard(
                    AnalogShaders::getAnalogInterferenceShader
            );
            RenderStateShard.TexturingStateShard uniformSetup = new RenderStateShard.TexturingStateShard(
                    "analog_interference_uniforms",
                    () -> {
                        Minecraft mc = Minecraft.getInstance();
                        float pt = mc.getTimer().getGameTimeDeltaPartialTick(true);
                        float time = mc.level != null ? ((mc.level.getGameTime() % 24000L) / 24000.0f) : 0f;
                        float rain = feed.getEffectiveRainLevel(pt);
                        float thunder = feed.getEffectiveThunderLevel(pt);
                        float quality = feed.getEffectiveSignalQuality();
                        float flash = feed.getEffectiveLightningFlash();

                        if (monitorTier == AnalogTier.WOOD) {
                            quality = Mth.clamp(quality * 0.88f, 0f, 1f);
                        } else if (monitorTier == AnalogTier.DIAMOND) {
                            quality = Mth.clamp(quality * 1.15f, 0f, 1f);
                            rain *= 0.75f;
                            thunder *= 0.75f;
                            flash *= 0.75f;
                        }

                        AnalogShaders.prepareUniforms(time, rain, thunder, quality, flash);
                    },
                    () -> {
                    }
            );

            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(shaderShard)
                    .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                    .setTexturingState(uniformSetup)
                    .setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .createCompositeState(false);

            return RenderType.create(
                    "analog_monitor_screen_" + tex.getPath() + "_" + monitorTier.getIdPrefix(),
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    false,
                    state
            );
        });
    }
}
