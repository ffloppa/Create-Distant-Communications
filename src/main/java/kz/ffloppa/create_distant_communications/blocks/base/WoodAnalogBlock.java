package kz.ffloppa.create_distant_communications.blocks.base;

public abstract class WoodAnalogBlock<T extends AnalogBEBehaivor> extends AnalogBlockBehaivor<T> {
    public WoodAnalogBlock(Properties properties) {
        super(properties, AnalogTier.WOOD);
    }
}
