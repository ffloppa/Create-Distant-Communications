package kz.ffloppa.create_distant_communications.blocks.base;

public abstract class IronAnalogBlock<T extends AnalogBEBehaivor> extends AnalogBlockBehaivor<T> {
    public IronAnalogBlock(Properties properties) {
        super(properties, AnalogTier.IRON);
    }
}
