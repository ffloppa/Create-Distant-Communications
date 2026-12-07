package kz.ffloppa.create_distant_communications.blocks.analog;

import kz.ffloppa.create_distant_communications.blocks.BlocksRegister;
import kz.ffloppa.create_distant_communications.blocks.base.DiamondAnalogBlock;
import kz.ffloppa.create_distant_communications.blocks.base.IronAnalogBlock;
import kz.ffloppa.create_distant_communications.blocks.base.WoodAnalogBlock;
import kz.ffloppa.create_distant_communications.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.fml.loading.FMLEnvironment;

public class AnalogSignalProcessorBlock extends IronAnalogBlock<AnalogSignalProcessor> {

    public AnalogSignalProcessorBlock(Properties properties) {
        super(properties);
    }

    public static InteractionResult handleUse(Level level, BlockPos pos) {
        if (level.isClientSide && FMLEnvironment.dist.isClient()) {
            ClientHooks.openProcessorConfigScreen(pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return handleUse(level, pos);
    }

    @Override
    public Class<AnalogSignalProcessor> getBlockEntityClass() {
        return AnalogSignalProcessor.class;
    }

    @Override
    public BlockEntityType<? extends AnalogSignalProcessor> getBlockEntityType() {
        return BlocksRegister.ANALOG_PROCESSOR_BE.get();
    }

    public static class Wood extends WoodAnalogBlock<AnalogSignalProcessor> {
        public Wood(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return handleUse(level, pos);
        }

        @Override
        public Class<AnalogSignalProcessor> getBlockEntityClass() {
            return AnalogSignalProcessor.class;
        }

        @Override
        public BlockEntityType<? extends AnalogSignalProcessor> getBlockEntityType() {
            return BlocksRegister.ANALOG_PROCESSOR_BE.get();
        }
    }

    public static class Iron extends AnalogSignalProcessorBlock {
        public Iron(Properties properties) {
            super(properties);
        }
    }

    public static class Diamond extends DiamondAnalogBlock<AnalogSignalProcessor> {
        public Diamond(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return handleUse(level, pos);
        }

        @Override
        public Class<AnalogSignalProcessor> getBlockEntityClass() {
            return AnalogSignalProcessor.class;
        }

        @Override
        public BlockEntityType<? extends AnalogSignalProcessor> getBlockEntityType() {
            return BlocksRegister.ANALOG_PROCESSOR_BE.get();
        }
    }
}
