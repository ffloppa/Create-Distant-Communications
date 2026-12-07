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

public class AnalogSignalRecieverBlock extends IronAnalogBlock<AnalogSignalReciever> {
    public AnalogSignalRecieverBlock(Properties properties) {
        super(properties);
    }

    public static InteractionResult handleUse(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AnalogSignalReciever receiver) {
            receiver.cycleChannel();
            player.displayClientMessage(
                    Component.translatable("message.create_distant_communications.channel_set", receiver.getChannel()),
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
    public Class<AnalogSignalReciever> getBlockEntityClass() {
        return AnalogSignalReciever.class;
    }

    @Override
    public BlockEntityType<? extends AnalogSignalReciever> getBlockEntityType() {
        return BlocksRegister.ANALOG_RECIEVER_BE.get();
    }

    public static class Wood extends WoodAnalogBlock<AnalogSignalReciever> {
        public Wood(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return handleUse(level, pos, player);
        }

        @Override
        public Class<AnalogSignalReciever> getBlockEntityClass() {
            return AnalogSignalReciever.class;
        }

        @Override
        public BlockEntityType<? extends AnalogSignalReciever> getBlockEntityType() {
            return BlocksRegister.ANALOG_RECIEVER_BE.get();
        }
    }

    public static class Iron extends AnalogSignalRecieverBlock {
        public Iron(Properties properties) {
            super(properties);
        }
    }

    public static class Diamond extends DiamondAnalogBlock<AnalogSignalReciever> {
        public Diamond(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return handleUse(level, pos, player);
        }

        @Override
        public Class<AnalogSignalReciever> getBlockEntityClass() {
            return AnalogSignalReciever.class;
        }

        @Override
        public BlockEntityType<? extends AnalogSignalReciever> getBlockEntityType() {
            return BlocksRegister.ANALOG_RECIEVER_BE.get();
        }
    }
}
