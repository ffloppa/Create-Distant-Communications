package kz.ffloppa.create_distant_communications.blocks.base;

public abstract class WoodDirectionalAnalogBlock<T extends AnalogBEBehaivor> extends DirectionalAnalogBlock<T> {
    public WoodDirectionalAnalogBlock(Properties properties) {
        super(properties, AnalogTier.WOOD);
    }
}
