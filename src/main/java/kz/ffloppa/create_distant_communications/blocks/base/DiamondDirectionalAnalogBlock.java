package kz.ffloppa.create_distant_communications.blocks.base;

public abstract class DiamondDirectionalAnalogBlock<T extends AnalogBEBehaivor> extends DirectionalAnalogBlock<T> {
    public DiamondDirectionalAnalogBlock(Properties properties) {
        super(properties, AnalogTier.DIAMOND);
    }
}
