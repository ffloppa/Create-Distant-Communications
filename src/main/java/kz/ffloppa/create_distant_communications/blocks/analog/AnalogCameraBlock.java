package kz.ffloppa.create_distant_communications.blocks.analog;

import kz.ffloppa.create_distant_communications.blocks.BlocksRegister;
import kz.ffloppa.create_distant_communications.blocks.base.DiamondDirectionalAnalogBlock;
import kz.ffloppa.create_distant_communications.blocks.base.IronDirectionalAnalogBlock;
import kz.ffloppa.create_distant_communications.blocks.base.WoodDirectionalAnalogBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;

public class AnalogCameraBlock extends IronDirectionalAnalogBlock<AnalogCamera> {
    private static final TerminalBoundingBox[] SIDE_TERMINALS = new TerminalBoundingBox[]{
            new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 0, 6, 6, 2, 10, 10)
                    .withColor(IDecoratedTerminal.RED),
            new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 14, 6, 6, 16, 10, 10)
                    .withColor(IDecoratedTerminal.BLUE)
    };

    public AnalogCameraBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected TerminalBoundingBox[] getTerminalBoxes() {
        return SIDE_TERMINALS;
    }

    @Override
    public Class<AnalogCamera> getBlockEntityClass() {
        return AnalogCamera.class;
    }

    @Override
    public BlockEntityType<? extends AnalogCamera> getBlockEntityType() {
        return BlocksRegister.ANALOG_CAMERA_BE.get();
    }

    public static class Wood extends WoodDirectionalAnalogBlock<AnalogCamera> {
        public Wood(Properties properties) {
            super(properties);
        }

        @Override
        protected TerminalBoundingBox[] getTerminalBoxes() {
            return SIDE_TERMINALS;
        }

        @Override
        public Class<AnalogCamera> getBlockEntityClass() {
            return AnalogCamera.class;
        }

        @Override
        public BlockEntityType<? extends AnalogCamera> getBlockEntityType() {
            return BlocksRegister.ANALOG_CAMERA_BE.get();
        }
    }

    public static class Iron extends AnalogCameraBlock {
        public Iron(Properties properties) {
            super(properties);
        }
    }

    public static class Diamond extends DiamondDirectionalAnalogBlock<AnalogCamera> {
        public Diamond(Properties properties) {
            super(properties);
        }

        @Override
        protected TerminalBoundingBox[] getTerminalBoxes() {
            return SIDE_TERMINALS;
        }

        @Override
        public Class<AnalogCamera> getBlockEntityClass() {
            return AnalogCamera.class;
        }

        @Override
        public BlockEntityType<? extends AnalogCamera> getBlockEntityType() {
            return BlocksRegister.ANALOG_CAMERA_BE.get();
        }
    }
}
