package kz.ffloppa.create_distant_communications.blocks.base;

public abstract class IronDirectionalAnalogBlock<T extends AnalogBEBehaivor> extends DirectionalAnalogBlock<T> {
    public IronDirectionalAnalogBlock(Properties properties) {
        super(properties, AnalogTier.IRON);
    }
}
