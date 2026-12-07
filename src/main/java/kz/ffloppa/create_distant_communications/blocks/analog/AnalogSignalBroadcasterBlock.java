package kz.ffloppa.create_distant_communications.blocks.analog;

import kz.ffloppa.create_distant_communications.blocks.BlocksRegister;
import kz.ffloppa.create_distant_communications.blocks.base.DiamondAnalogBlock;
import kz.ffloppa.create_distant_communications.blocks.base.IronAnalogBlock;
import kz.ffloppa.create_distant_communications.blocks.base.WoodAnalogBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class AnalogSignalBroadcasterBlock extends IronAnalogBlock<AnalogSignalBroadcaster> {

    public AnalogSignalBroadcasterBlock(Properties properties) {
        super(properties);
    }

    public static InteractionResult handleUse(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AnalogSignalBroadcaster broadcaster) {
            broadcaster.cycleChannel();
            player.displayClientMessage(
                    Component.translatable("message.create_distant_communications.channel_set", broadcaster.getChannel()),
                    true
            );
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return handleUse(level, pos, player);
    }

    @Override
    public Class<AnalogSignalBroadcaster> getBlockEntityClass() {
        return AnalogSignalBroadcaster.class;
    }

    @Override
    public BlockEntityType<? extends AnalogSignalBroadcaster> getBlockEntityType() {
        return BlocksRegister.ANALOG_BROADCASTER_BE.get();
    }

    public static class Wood extends WoodAnalogBlock<AnalogSignalBroadcaster> {
        public Wood(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return handleUse(level, pos, player);
        }

        @Override
        public Class<AnalogSignalBroadcaster> getBlockEntityClass() {
            return AnalogSignalBroadcaster.class;
        }

        @Override
        public BlockEntityType<? extends AnalogSignalBroadcaster> getBlockEntityType() {
            return BlocksRegister.ANALOG_BROADCASTER_BE.get();
        }
    }

    public static class Iron extends AnalogSignalBroadcasterBlock {
        public Iron(Properties properties) {
            super(properties);
        }
    }

    public static class Diamond extends DiamondAnalogBlock<AnalogSignalBroadcaster> {
        public Diamond(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return handleUse(level, pos, player);
        }

        @Override
        public Class<AnalogSignalBroadcaster> getBlockEntityClass() {
            return AnalogSignalBroadcaster.class;
        }

        @Override
        public BlockEntityType<? extends AnalogSignalBroadcaster> getBlockEntityType() {
            return BlocksRegister.ANALOG_BROADCASTER_BE.get();
        }
    }
}
