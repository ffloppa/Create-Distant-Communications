package kz.ffloppa.create_distant_communications.blocks.base;

public abstract class DiamondAnalogBlock<T extends AnalogBEBehaivor> extends AnalogBlockBehaivor<T> {
    public DiamondAnalogBlock(Properties properties) {
        super(properties, AnalogTier.DIAMOND);
    }
}
