package kz.ffloppa.create_distant_communications.blocks.analog;

import kz.ffloppa.create_distant_communications.blocks.BlocksRegister;
import kz.ffloppa.create_distant_communications.blocks.base.DiamondAnalogBlock;
import kz.ffloppa.create_distant_communications.blocks.base.IronAnalogBlock;
import kz.ffloppa.create_distant_communications.blocks.base.WoodAnalogBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class AnalogSignalSenderBlock extends IronAnalogBlock<AnalogSignalSender> {
    public AnalogSignalSenderBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<AnalogSignalSender> getBlockEntityClass() {
        return AnalogSignalSender.class;
    }

    @Override
    public BlockEntityType<? extends AnalogSignalSender> getBlockEntityType() {
        return BlocksRegister.ANALOG_SENDER_BE.get();
    }

    public static class Wood extends WoodAnalogBlock<AnalogSignalSender> {
        public Wood(Properties properties) {
            super(properties);
        }

        @Override
        public Class<AnalogSignalSender> getBlockEntityClass() {
            return AnalogSignalSender.class;
        }

        @Override
        public BlockEntityType<? extends AnalogSignalSender> getBlockEntityType() {
            return BlocksRegister.ANALOG_SENDER_BE.get();
        }
    }

    public static class Iron extends AnalogSignalSenderBlock {
        public Iron(Properties properties) {
            super(properties);
        }
    }

    public static class Diamond extends DiamondAnalogBlock<AnalogSignalSender> {
        public Diamond(Properties properties) {
            super(properties);
        }

        @Override
        public Class<AnalogSignalSender> getBlockEntityClass() {
            return AnalogSignalSender.class;
        }

        @Override
        public BlockEntityType<? extends AnalogSignalSender> getBlockEntityType() {
            return BlocksRegister.ANALOG_SENDER_BE.get();
        }
    }
}
