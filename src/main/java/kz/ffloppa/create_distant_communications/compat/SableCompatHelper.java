package kz.ffloppa.create_distant_communications.compat;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Server-safe utility wrappers around {@link SableCompanion} for projecting SubLevel
 * (Sable / Create Aeronautics physics contraptions) coordinates, poses, and distances
 * into overworld space without ever referencing client-only classes.
 */
public final class SableCompatHelper {
    private SableCompatHelper() {
    }

    public static Vec3 projectOutOfSubLevel(Level level, Vec3 pos) {
        if (level == null || pos == null) {
            return pos;
        }
        return SableCompanion.INSTANCE.projectOutOfSubLevel(level, pos);
    }

    public static Vec3 projectBlockCenterOutOfSubLevel(Level level, BlockPos pos) {
        return projectOutOfSubLevel(level, Vec3.atCenterOf(pos));
    }

    public static BlockPos projectBlockPosOutOfSubLevel(Level level, BlockPos pos) {
        return BlockPos.containing(projectBlockCenterOutOfSubLevel(level, pos));
    }

    public static double distanceSquared(Level level, Position a, Position b) {
        if (level == null) {
            double dx = a.x() - b.x();
            double dy = a.y() - b.y();
            double dz = a.z() - b.z();
            return dx * dx + dy * dy + dz * dz;
        }
        return SableCompanion.INSTANCE.distanceSquaredWithSubLevels(level, a, b);
    }

    public static double distanceSquared(Level level, BlockPos a, BlockPos b) {
        return distanceSquared(level, Vec3.atCenterOf(a), Vec3.atCenterOf(b));
    }

    public static double distance(Level level, BlockPos a, BlockPos b) {
        return Math.sqrt(distanceSquared(level, a, b));
    }

    public static double distance(Level level, Position a, Position b) {
        return Math.sqrt(distanceSquared(level, a, b));
    }

    public static boolean isInSubLevel(Level level, Vec3i pos) {
        return level != null && SableCompanion.INSTANCE.isInPlotGrid(level, pos);
    }

    @Nullable
    public static Pose3dc getLogicalPose(Level level, Vec3i pos) {
        if (level == null) {
            return null;
        }
        SubLevelAccess access = SableCompanion.INSTANCE.getContaining(level, pos);
        return access != null ? access.logicalPose() : null;
    }
}
