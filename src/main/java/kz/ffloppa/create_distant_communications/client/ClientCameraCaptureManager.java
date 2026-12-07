package kz.ffloppa.create_distant_communications.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import kz.ffloppa.create_distant_communications.AnalogVideo;
import kz.ffloppa.create_distant_communications.Create_distant_communications;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogCamera;
import kz.ffloppa.create_distant_communications.entities.EntitiesRegister;
import kz.ffloppa.create_distant_communications.entities.InvisibleCameraEntity;
import kz.ffloppa.create_distant_communications.network.C2SStartTransmissionData;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaterniondc;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = Create_distant_communications.MODID, value = Dist.CLIENT)
public final class ClientCameraCaptureManager {
    private static final Set<BlockPos> ACTIVE_CAMERAS = ConcurrentHashMap.newKeySet();
    private static final Map<BlockPos, Long> LAST_CAPTURE_TICKS = new ConcurrentHashMap<>();
    private static final Queue<C2SStartTransmissionData> PENDING_STRIPS = new ArrayDeque<>();
    private static final int STRIPS_PER_TICK = 20;
    private static final int MAX_PENDING_STRIPS = 80;

    private static boolean isCapturing = false;
    private static int roundRobinIndex = 0;
    private static int frameIdCounter = 0;

    private static RenderTarget captureTarget;
    private static ByteBuffer pixelBuffer;
    private static InvisibleCameraEntity fallbackCameraEntity;

    private ClientCameraCaptureManager() {
    }

    public static void setCameraState(BlockPos pos, boolean streamingActive) {
        if (pos == null) return;
        BlockPos immutable = pos.immutable();
        if (streamingActive) {
            ACTIVE_CAMERAS.add(immutable);
        } else {
            ACTIVE_CAMERAS.remove(immutable);
        }
    }

    public static void removeCamera(BlockPos pos) {
        if (pos != null) {
            ACTIVE_CAMERAS.remove(pos);
            LAST_CAPTURE_TICKS.remove(pos);
        }
    }

    public static boolean isCapturingNow() {
        return isCapturing;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            PENDING_STRIPS.clear();
            return;
        }

        // Prune unloaded or inactive cameras
        ACTIVE_CAMERAS.removeIf(pos -> !mc.level.isLoaded(pos)
                || !(mc.level.getBlockEntity(pos) instanceof AnalogCamera cam)
                || !cam.isStreamingActive());

        // Stream strips naturally across ticks
        for (int i = 0; i < STRIPS_PER_TICK && !PENDING_STRIPS.isEmpty(); i++) {
            C2SStartTransmissionData strip = PENDING_STRIPS.poll();
            if (strip != null) {
                PacketDistributor.sendToServer(strip);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderFramePre(RenderFrameEvent.Pre event) {
        if (isCapturing || ACTIVE_CAMERAS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        if (PENDING_STRIPS.size() >= MAX_PENDING_STRIPS) {
            return;
        }

        long gameTime = mc.level.getGameTime();
        List<BlockPos> list = new ArrayList<>(ACTIVE_CAMERAS);
        if (list.isEmpty()) {
            return;
        }
        int n = list.size();
        for (int attempt = 0; attempt < n; attempt++) {
            BlockPos camPos = list.get(Math.floorMod(roundRobinIndex++, n));
            if (!mc.level.isLoaded(camPos) || !(mc.level.getBlockEntity(camPos) instanceof AnalogCamera cam)) {
                ACTIVE_CAMERAS.remove(camPos);
                LAST_CAPTURE_TICKS.remove(camPos);
                continue;
            }
            if (!cam.isStreamingActive() || !cam.isWorking()) {
                continue;
            }
            long interval = cam.getTier().getCameraIntervalTicks();
            long last = LAST_CAPTURE_TICKS.getOrDefault(camPos, -100L);
            if (gameTime - last < interval) {
                continue;
            }
            LAST_CAPTURE_TICKS.put(camPos, gameTime);
            captureCamera(mc, cam, event.getPartialTick());
            break;
        }
    }

    private static void captureCamera(Minecraft mc, AnalogCamera cam, DeltaTracker deltaTracker) {
        float pt = deltaTracker.getGameTimeDeltaPartialTick(true);
        BlockPos camPos = cam.getBlockPos();
        ClientSubLevelAccess subAccess = SableCompanion.INSTANCE.getContainingClient(camPos);
        Pose3dc subLevelPose = subAccess != null ? subAccess.renderPose(pt) : null;

        Direction facing = cam.getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? cam.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
        Vec3 localLens = camPos.getCenter().add(facing.getStepX() * 0.55, 0.05, facing.getStepZ() * 0.55);

        Entity viewEntity;
        Vec3 targetSubLevelWorldPos = null;
        if (subLevelPose != null) {
            targetSubLevelWorldPos = subLevelPose.transformPosition(localLens);
            viewEntity = prepareFallbackEntity(mc, targetSubLevelWorldPos, facing.toYRot(), 0f);
        } else {
            viewEntity = resolveCameraEntity(mc, cam);
        }
        if (viewEntity == null) {
            return;
        }

        ensureBuffers();
        isCapturing = true;

        RenderSystem.backupProjectionMatrix();
        VertexSorting prevSorting = RenderSystem.getVertexSorting();
        boolean prevHideGui = mc.options.hideGui;
        Entity prevCameraEntity = mc.getCameraEntity();
        RenderTarget mainTarget = mc.getMainRenderTarget();
        Camera mainCamera = mc.gameRenderer.getMainCamera();

        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix();
        modelViewStack.identity();
        RenderSystem.applyModelViewMatrix();

        try {
            mc.options.hideGui = true;
            mc.setCameraEntity(viewEntity);

            mc.gameRenderer.lightTexture().updateLightTexture(pt);
            mainCamera.setup(mc.level, viewEntity, false, false, pt);

            if (subLevelPose != null && targetSubLevelWorldPos != null) {
                double appliedEye = mainCamera.getPosition().y - targetSubLevelWorldPos.y;
                if (Math.abs(appliedEye) > 1e-4) {
                    prepareFallbackEntity(mc, targetSubLevelWorldPos.add(0.0, -appliedEye, 0.0), facing.toYRot(), 0f);
                    mainCamera.setup(mc.level, viewEntity, false, false, pt);
                }
                Quaterniondc sq = subLevelPose.orientation();
                Quaternionf shipQuat = new Quaternionf((float) sq.x(), (float) sq.y(), (float) sq.z(), (float) sq.w());
                Quaternionf worldRot = new Quaternionf(shipQuat).mul(mainCamera.rotation());
                mainCamera.rotation().set(worldRot);
                mainCamera.getLookVector().rotate(shipQuat);
                mainCamera.getUpVector().rotate(shipQuat);
                mainCamera.getLeftVector().rotate(shipQuat);
            }

            mainTarget.bindWrite(true);
            RenderSystem.viewport(0, 0, mainTarget.width, mainTarget.height);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);

            float aspect = (float) AnalogVideo.WIDTH / (float) AnalogVideo.HEIGHT;
            float farPlane = Math.max(64.0f, mc.gameRenderer.getRenderDistance() * 4.0f);
            Matrix4f projMat = new Matrix4f().perspective((float) Math.toRadians(70.0), aspect, 0.05f, farPlane);
            Matrix4f frustumMat = new Matrix4f().rotation(mainCamera.rotation().conjugate(new Quaternionf()));

            RenderSystem.setProjectionMatrix(projMat, VertexSorting.DISTANCE_TO_ORIGIN);
            Lighting.setupLevel();

            mc.levelRenderer.prepareCullFrustum(mainCamera.getPosition(), frustumMat, projMat);
            mc.levelRenderer.renderLevel(
                    deltaTracker,
                    false,
                    mainCamera,
                    mc.gameRenderer,
                    mc.gameRenderer.lightTexture(),
                    frustumMat,
                    projMat
            );

            // GPU-downsample mainTarget into 160x120 captureTarget so entities, players, particles & weather are included
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, mainTarget.frameBufferId);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, captureTarget.frameBufferId);
            GL30.glBlitFramebuffer(
                    0, 0, mainTarget.width, mainTarget.height,
                    0, 0, AnalogVideo.WIDTH, AnalogVideo.HEIGHT,
                    GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR
            );

            RenderSystem.bindTexture(captureTarget.getColorTextureId());
            pixelBuffer.clear();
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixelBuffer);

            int frameId = frameIdCounter++;
            for (int strip = 0; strip < AnalogVideo.TOTAL_STRIPS; strip++) {
                byte[] encoded = AnalogVideo.encodeStripRgb565(
                        pixelBuffer,
                        AnalogVideo.WIDTH,
                        AnalogVideo.HEIGHT,
                        strip,
                        AnalogVideo.STRIP_HEIGHT
                );
                if (encoded.length > 0) {
                    PENDING_STRIPS.add(new C2SStartTransmissionData(
                            cam.getBlockPos().immutable(),
                            frameId,
                            strip,
                            AnalogVideo.TOTAL_STRIPS,
                            encoded
                    ));
                }
            }
        } catch (Throwable t) {
            Create_distant_communications.LOGGER.warning("Camera capture error: " + t.getMessage());
        } finally {
            modelViewStack.popMatrix();
            RenderSystem.applyModelViewMatrix();

            Entity restoreEntity = prevCameraEntity != null ? prevCameraEntity : mc.player;
            mc.setCameraEntity(prevCameraEntity);
            if (restoreEntity != null && mc.level != null) {
                mainCamera.setup(
                        mc.level,
                        restoreEntity,
                        !mc.options.getCameraType().isFirstPerson(),
                        mc.options.getCameraType().isMirrored(),
                        pt
                );
            }
            mc.options.hideGui = prevHideGui;

            RenderSystem.restoreProjectionMatrix();
            if (prevSorting != null) {
                RenderSystem.setProjectionMatrix(RenderSystem.getProjectionMatrix(), prevSorting);
            }
            mainTarget.bindWrite(true);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            RenderSystem.viewport(0, 0, mc.getWindow().getWidth(), mc.getWindow().getHeight());
            mc.levelRenderer.needsUpdate();
            isCapturing = false;
        }
    }

    private static Entity resolveCameraEntity(Minecraft mc, AnalogCamera cam) {
        if (mc.level == null) return null;
        int id = cam.getCameraEntityId();
        if (id >= 0) {
            Entity e = mc.level.getEntity(id);
            if (e != null && !e.isRemoved()) {
                return e;
            }
        }
        Direction facing = cam.getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? cam.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
        Vec3 pos = cam.getBlockPos().getCenter().add(facing.getStepX() * 0.55, 0.05, facing.getStepZ() * 0.55);
        return prepareFallbackEntity(mc, pos, facing.toYRot(), 0f);
    }

    private static Entity prepareFallbackEntity(Minecraft mc, Vec3 pos, float yaw, float pitch) {
        if (mc.level == null) return null;
        if (fallbackCameraEntity == null || fallbackCameraEntity.level() != mc.level) {
            fallbackCameraEntity = EntitiesRegister.INVISIBLE_CAMERA.get().create(mc.level);
        }
        if (fallbackCameraEntity == null) {
            return null;
        }
        fallbackCameraEntity.setPos(pos.x, pos.y, pos.z);
        fallbackCameraEntity.xo = pos.x;
        fallbackCameraEntity.yo = pos.y;
        fallbackCameraEntity.zo = pos.z;
        fallbackCameraEntity.setYRot(yaw);
        fallbackCameraEntity.yRotO = yaw;
        fallbackCameraEntity.setXRot(pitch);
        fallbackCameraEntity.xRotO = pitch;
        return fallbackCameraEntity;
    }

    private static void ensureBuffers() {
        if (captureTarget == null) {
            captureTarget = new TextureTarget(AnalogVideo.WIDTH, AnalogVideo.HEIGHT, true, Minecraft.ON_OSX);
        }
        if (pixelBuffer == null) {
            pixelBuffer = BufferUtils.createByteBuffer(AnalogVideo.WIDTH * AnalogVideo.HEIGHT * 4);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE_CAMERAS.clear();
        LAST_CAPTURE_TICKS.clear();
        PENDING_STRIPS.clear();
        fallbackCameraEntity = null;
        if (captureTarget != null) {
            captureTarget.destroyBuffers();
            captureTarget = null;
        }
    }
}
