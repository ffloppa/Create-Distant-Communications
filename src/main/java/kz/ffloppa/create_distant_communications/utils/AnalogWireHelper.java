package kz.ffloppa.create_distant_communications.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.patryk3211.powergrid.electricity.base.ElectricBehaviour;
import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.wire.BaseWireEntity;
import org.patryk3211.powergrid.electricity.wire.BlockWireEndpoint;

import java.util.*;

public final class AnalogWireHelper {
    private AnalogWireHelper() {
    }

    /**
     * Traverses adjacent blocks and PowerGrid copper wire connections up to {@code maxHops}
     * and returns all matching BlockEntities.
     */
    public static <T extends BlockEntity> List<T> findAllConnected(Level level, BlockPos origin, Class<T> targetClass, int maxHops) {
        List<T> found = new ArrayList<>();
        if (level == null || origin == null) {
            return found;
        }

        Set<BlockPos> visited = new HashSet<>();
        Queue<Map.Entry<BlockPos, Integer>> queue = new ArrayDeque<>();
        visited.add(origin);
        queue.add(Map.entry(origin, 0));

        while (!queue.isEmpty()) {
            Map.Entry<BlockPos, Integer> curr = queue.poll();
            BlockPos pos = curr.getKey();
            int depth = curr.getValue();
            if (!level.isLoaded(pos)) {
                continue;
            }

            BlockEntity be = level.getBlockEntity(pos);
            if (depth > 0 && targetClass.isInstance(be)) {
                T casted = targetClass.cast(be);
                if (!found.contains(casted)) {
                    found.add(casted);
                }
            }

            if (depth >= maxHops) {
                continue;
            }

            if (depth == 0) {
                for (Direction dir : Direction.values()) {
                    BlockPos np = pos.relative(dir);
                    if (visited.add(np)) {
                        queue.add(Map.entry(np, depth + 1));
                    }
                }
            }

            if (be instanceof ElectricBlockEntity ebe) {
                ElectricBehaviour eb = ebe.getElectricBehaviour();
                if (eb != null) {
                    for (Set<BaseWireEntity> set : eb.getConnections().values()) {
                        for (BaseWireEntity wireEntity : set) {
                            if (wireEntity == null || wireEntity.isRemoved()) continue;
                            if (wireEntity.getEndpoint1() instanceof BlockWireEndpoint ep1) {
                                BlockPos epPos = ep1.getPos().immutable();
                                if (visited.add(epPos)) {
                                    queue.add(Map.entry(epPos, depth + 1));
                                }
                            }
                            if (wireEntity.getEndpoint2() instanceof BlockWireEndpoint ep2) {
                                BlockPos epPos = ep2.getPos().immutable();
                                if (visited.add(epPos)) {
                                    queue.add(Map.entry(epPos, depth + 1));
                                }
                            }
                        }
                    }
                }
            }
        }
        return found;
    }

    @Nullable
    public static <T extends BlockEntity> T findFirstConnected(Level level, BlockPos origin, Class<T> targetClass, int maxHops) {
        List<T> list = findAllConnected(level, origin, targetClass, maxHops);
        return list.isEmpty() ? null : list.get(0);
    }
}
