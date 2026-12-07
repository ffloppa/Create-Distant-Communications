package kz.ffloppa.create_distant_communications.blocks.analog;

import kz.ffloppa.create_distant_communications.blocks.BlocksRegister;
import kz.ffloppa.create_distant_communications.blocks.base.DiamondDirectionalAnalogBlock;
import kz.ffloppa.create_distant_communications.blocks.base.IronDirectionalAnalogBlock;
import kz.ffloppa.create_distant_communications.blocks.base.WoodDirectionalAnalogBlock;
import kz.ffloppa.create_distant_communications.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.fml.loading.FMLEnvironment;

public class AnalogMonitorBlock extends IronDirectionalAnalogBlock<AnalogMonitor> {
    public AnalogMonitorBlock(Properties properties) {
        super(properties);
    }

    public static InteractionResult handleUse(Level level, BlockPos pos) {
        if (level.isClientSide && FMLEnvironment.dist.isClient()) {
            BlockPos targetPos = pos;
            if (level.getBlockEntity(pos) instanceof AnalogMonitor monitor && monitor.getLinkedReceiverPos() != null) {
                targetPos = monitor.getLinkedReceiverPos();
            }
            ClientHooks.openOperatorScreen(targetPos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return handleUse(level, pos);
    }

    @Override
    public Class<AnalogMonitor> getBlockEntityClass() {
        return AnalogMonitor.class;
    }

    @Override
    public BlockEntityType<? extends AnalogMonitor> getBlockEntityType() {
        return BlocksRegister.ANALOG_MONITOR_BE.get();
    }

    public static class Wood extends WoodDirectionalAnalogBlock<AnalogMonitor> {
        public Wood(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return handleUse(level, pos);
        }

        @Override
        public Class<AnalogMonitor> getBlockEntityClass() {
            return AnalogMonitor.class;
        }

        @Override
        public BlockEntityType<? extends AnalogMonitor> getBlockEntityType() {
            return BlocksRegister.ANALOG_MONITOR_BE.get();
        }
    }

    public static class Iron extends AnalogMonitorBlock {
        public Iron(Properties properties) {
            super(properties);
        }
    }

    public static class Diamond extends DiamondDirectionalAnalogBlock<AnalogMonitor> {
        public Diamond(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return handleUse(level, pos);
        }

        @Override
        public Class<AnalogMonitor> getBlockEntityClass() {
            return AnalogMonitor.class;
        }

        @Override
        public BlockEntityType<? extends AnalogMonitor> getBlockEntityType() {
            return BlocksRegister.ANALOG_MONITOR_BE.get();
        }
    }
}
