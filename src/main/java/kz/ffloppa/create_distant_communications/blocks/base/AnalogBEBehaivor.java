package kz.ffloppa.create_distant_communications.blocks.base;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.sim.ElectricWire;

public class AnalogBEBehaivor extends ElectricBlockEntity {
    protected ElectricWire wire;

    public AnalogBEBehaivor(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
    }

    /**
     * Hook invoked by {@link AnalogBlockBehaivor} and {@link DirectionalAnalogBlock}
     * right before Sable moves this block into or out of a SubLevel.
     */
    public void onBeforeSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
    }

    /**
     * Hook invoked by {@link AnalogBlockBehaivor} and {@link DirectionalAnalogBlock}
     * right after Sable moves this block into or out of a SubLevel.
     */
    public void onAfterSubLevelMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
    }

    public AnalogTier getTier() {
        if (getBlockState().getBlock() instanceof ITieredAnalogBlock tiered) {
            return tiered.getTier();
        }
        return AnalogTier.IRON;
    }

    public boolean isWorking() {
        return wire != null && Math.abs(wire.current()) > getTier().getMinCurrent();
    }

    public float getPowerFactor() {
        if (wire == null) {
            return 0f;
        }
        float fullCurrent = getTier().getMinCurrent() * 4.0f;
        return Mth.clamp((float) (Math.abs(wire.current()) / fullCurrent), 0f, 1f);
    }

    @Override
    public void electricalTick() {
        applyPower(wire);
    }

    @Override
    public void buildCircuit(CircuitBuilder builder) {
        builder.setTerminalCount(2);
        wire = builder.connect(resistance(), builder.terminalNode(0), builder.terminalNode(1));
    }
}
