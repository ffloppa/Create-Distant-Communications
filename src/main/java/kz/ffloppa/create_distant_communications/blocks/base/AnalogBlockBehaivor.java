package kz.ffloppa.create_distant_communications.blocks.base;

import com.simibubi.create.foundation.block.IBE;
import dev.ryanhcode.sable.api.block.BlockSubLevelAssemblyListener;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import org.patryk3211.powergrid.electricity.base.HorizontalAxisElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;

import java.util.List;

public abstract class AnalogBlockBehaivor<T extends AnalogBEBehaivor> extends HorizontalAxisElectricBlock
        implements IBE<T>, ITieredAnalogBlock, BlockSubLevelAssemblyListener {
    private static final TerminalBoundingBox[] TERMINALS = new TerminalBoundingBox[]{
            new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 6, 6, 0, 10, 10, 2)
                    .withColor(IDecoratedTerminal.RED),
            new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 6, 6, 14, 10, 10, 16)
                    .withColor(IDecoratedTerminal.BLUE)
    };

    private final AnalogTier tier;

    public AnalogBlockBehaivor(Properties properties) {
        this(properties, AnalogTier.IRON);
    }

    public AnalogBlockBehaivor(Properties properties, AnalogTier tier) {
        super(properties);
        this.tier = tier;
        setTerminalCollection(horizontalZTerminals(this, TERMINALS, Shapes.block()));
    }

    @Override
    public AnalogTier getTier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        appendTierTooltip(tooltip);
    }

    @Override
    public void beforeMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        BlockEntity be = originLevel.getBlockEntity(oldPos);
        if (be instanceof AnalogBEBehaivor analogBe) {
            analogBe.onBeforeSubLevelMove(originLevel, resultingLevel, newState, oldPos, newPos);
        }
    }

    @Override
    public void afterMove(ServerLevel originLevel, ServerLevel resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        BlockEntity be = resultingLevel.getBlockEntity(newPos);
        if (be instanceof AnalogBEBehaivor analogBe) {
            analogBe.onAfterSubLevelMove(originLevel, resultingLevel, newState, oldPos, newPos);
        }
    }
}
