package kz.ffloppa.create_distant_communications.blocks.analog;

import dev.ryanhcode.sable.companion.math.Pose3dc;
import kz.ffloppa.create_distant_communications.blocks.base.AbstractAnalogDevice;
import kz.ffloppa.create_distant_communications.client.ClientHooks;
import kz.ffloppa.create_distant_communications.compat.SableCompatHelper;
import kz.ffloppa.create_distant_communications.data.BytesData;
import kz.ffloppa.create_distant_communications.data.DataType;
import kz.ffloppa.create_distant_communications.data.VideoStripData;
import kz.ffloppa.create_distant_communications.entities.InvisibleCameraEntity;
import kz.ffloppa.create_distant_communications.utils.AnalogWireHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.List;

import static kz.ffloppa.create_distant_communications.entities.EntitiesRegister.INVISIBLE_CAMERA;

public class AnalogCamera extends AbstractAnalogDevice {
    private byte[] lastFrameBytes = new byte[0];
    private InvisibleCameraEntity cameraEntity;
    private int cameraEntityId = -1;
    private boolean streamingActive = false;

    public AnalogCamera(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
    }

    public boolean isStreamingActive() {
        return streamingActive;
    }

    public int getCameraEntityId() {
        return cameraEntityId;
    }

    public void setStreamingActive(boolean active) {
        if (this.streamingActive != active) {
            this.streamingActive = active;
            setChanged();
            sendData();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            if (FMLEnvironment.dist.isClient()) {
                ClientHooks.registerActiveCamera(worldPosition, streamingActive && isWorking());
            }
            return;
        }

        if (level instanceof ServerLevel serverLevel) {
            ensureCameraEntity(serverLevel);
            if (!isWorking() && streamingActive) {
                setStreamingActive(false);
            }
        }
    }

    @Override
    public void update(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            ensureCameraEntity(serverLevel);
        }
    }

    private void ensureCameraEntity(ServerLevel serverLevel) {
        Direction facing = getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;

        Vec3 localMountPos = worldPosition.getCenter().add(facing.getStepX() * 0.55, 0.05, facing.getStepZ() * 0.55);
        Vec3 mountPos = SableCompatHelper.projectOutOfSubLevel(serverLevel, localMountPos);

        Vec3 localForward = new Vec3(facing.getStepX(), 0.0, facing.getStepZ());
        Vec3 worldForward = localForward;
        Pose3dc pose = SableCompatHelper.getLogicalPose(serverLevel, worldPosition);
        if (pose != null) {
            worldForward = pose.transformNormal(localForward);
        }
        float yaw = (float) (Mth.atan2(-worldForward.x, worldForward.z) * Mth.RAD_TO_DEG);
        double horiz = Math.sqrt(worldForward.x * worldForward.x + worldForward.z * worldForward.z);
        float pitch = (float) (-Mth.atan2(worldForward.y, Math.max(1e-6, horiz)) * Mth.RAD_TO_DEG);

        if (cameraEntity == null || cameraEntity.isRemoved()) {
            // Re-acquire existing camera entity after chunk reload to prevent duplicates
            List<InvisibleCameraEntity> nearby = serverLevel.getEntitiesOfClass(
                    InvisibleCameraEntity.class,
                    new AABB(mountPos.x - 1.5, mountPos.y - 1.5, mountPos.z - 1.5,
                            mountPos.x + 1.5, mountPos.y + 1.5, mountPos.z + 1.5)
            );
            if (!nearby.isEmpty()) {
                cameraEntity = nearby.get(0);
            } else {
                cameraEntity = INVISIBLE_CAMERA.get().spawn(serverLevel, BlockPos.containing(mountPos), MobSpawnType.COMMAND);
            }
        }

        if (cameraEntity != null && !cameraEntity.isRemoved()) {
            cameraEntity.setPos(mountPos.x, mountPos.y, mountPos.z);
            cameraEntity.setYRot(yaw);
            cameraEntity.setXRot(pitch);
            cameraEntity.yRotO = yaw;
            cameraEntity.xRotO = pitch;
            if (cameraEntityId != cameraEntity.getId()) {
                cameraEntityId = cameraEntity.getId();
                setChanged();
                sendData();
            }
        }
    }

    @Override
    public void onBeforeSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        if (cameraEntity != null && !cameraEntity.isRemoved()) {
            cameraEntity.discard();
        }
        cameraEntity = null;
    }

    @Override
    public void onAfterSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        cameraEntity = null;
        cameraEntityId = -1;
        ensureCameraEntity(resultingLevel);
    }

    public void handleClientStrip(VideoStripData strip) {
        if (level == null || level.isClientSide || !isWorking() || strip == null) {
            return;
        }
        this.lastFrameBytes = strip.getPixels();
        AnalogSignalProcessor processor = findConnectedProcessor();
        if (processor != null && processor.isWorking()) {
            processor.onCameraStrip(strip);
        }
    }

    private AnalogSignalProcessor findConnectedProcessor() {
        return AnalogWireHelper.findFirstConnected(level, worldPosition, AnalogSignalProcessor.class, 3);
    }

    @Override
    public DataType getDataType() {
        return new BytesData(lastFrameBytes);
    }

    @Override
    public void remove() {
        if (level != null && !level.isClientSide && cameraEntity != null && !cameraEntity.isRemoved()) {
            cameraEntity.discard();
        }
        if (level != null && level.isClientSide && FMLEnvironment.dist.isClient()) {
            ClientHooks.unregisterActiveCamera(worldPosition);
        }
        super.remove();
    }

    @Override
    public void invalidate() {
        if (level != null && level.isClientSide && FMLEnvironment.dist.isClient()) {
            ClientHooks.unregisterActiveCamera(worldPosition);
        }
        super.invalidate();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("StreamingActive", streamingActive);
        tag.putInt("CameraEntityId", cameraEntityId);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        streamingActive = tag.getBoolean("StreamingActive");
        if (tag.contains("CameraEntityId")) {
            cameraEntityId = tag.getInt("CameraEntityId");
        }
    }
}
