package kz.ffloppa.create_distant_communications.items;

import kz.ffloppa.create_distant_communications.blocks.analog.AnalogMonitor;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogSignalProcessor;
import kz.ffloppa.create_distant_communications.blocks.analog.AnalogSignalReciever;
import kz.ffloppa.create_distant_communications.client.ClientHooks;
import kz.ffloppa.create_distant_communications.utils.AnalogWireHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class FpvHeadsetItem extends Item implements Equipable {
    private static final String TAG_BOUND_POS = "BoundPos";
    private static final String TAG_BOUND_DIM = "BoundDim";

    public FpvHeadsetItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return super.useOn(context);
        }

        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        BlockEntity be = level.getBlockEntity(clicked);

        BlockPos bindTarget = null;
        if (be instanceof AnalogSignalReciever) {
            bindTarget = clicked.immutable();
        } else if (be instanceof AnalogMonitor monitor) {
            bindTarget = monitor.getLinkedReceiverPos() != null ? monitor.getLinkedReceiverPos() : clicked.immutable();
        } else if (be instanceof AnalogSignalProcessor proc) {
            AnalogSignalReciever rx = AnalogWireHelper.findFirstConnected(level, clicked, AnalogSignalReciever.class, 3);
            bindTarget = rx != null ? rx.getBlockPos().immutable() : proc.getBlockPos().immutable();
        }

        if (bindTarget == null) {
            return super.useOn(context);
        }

        if (!level.isClientSide) {
            BlockPos finalTarget = bindTarget;
            String dim = level.dimension().location().toString();
            CustomData.update(DataComponents.CUSTOM_DATA, context.getItemInHand(), tag -> {
                tag.putLong(TAG_BOUND_POS, finalTarget.asLong());
                tag.putString(TAG_BOUND_DIM, dim);
            });
            player.displayClientMessage(
                    Component.translatable("message.create_distant_communications.headset_bound",
                            finalTarget.getX(), finalTarget.getY(), finalTarget.getZ()),
                    true
            );
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (player.isShiftKeyDown()) {
            return super.use(level, player, usedHand);
        }

        BlockPos boundPos = getBoundReceiverPos(stack, level);
        if (boundPos != null) {
            if (level.isClientSide && FMLEnvironment.dist.isClient()) {
                ClientHooks.openOperatorScreen(boundPos);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        return super.use(level, player, usedHand);
    }

    @Nullable
    public static BlockPos getBoundReceiverPos(ItemStack stack, Level level) {
        if (stack.isEmpty() || !(stack.getItem() instanceof FpvHeadsetItem) || level == null) {
            return null;
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return null;
        }
        CompoundTag tag = customData.copyTag();
        if (!tag.contains(TAG_BOUND_POS) || !tag.contains(TAG_BOUND_DIM)) {
            return null;
        }
        String dim = level.dimension().location().toString();
        if (!dim.equals(tag.getString(TAG_BOUND_DIM))) {
            return null;
        }
        return BlockPos.of(tag.getLong(TAG_BOUND_POS));
    }

    public static boolean isPlayerBoundToStation(Player player, Level level, BlockPos stationPos) {
        if (player == null || level == null || stationPos == null) {
            return false;
        }
        BlockPos head = getBoundReceiverPos(player.getItemBySlot(EquipmentSlot.HEAD), level);
        if (stationPos.equals(head)) {
            return true;
        }
        BlockPos main = getBoundReceiverPos(player.getMainHandItem(), level);
        if (stationPos.equals(main)) {
            return true;
        }
        BlockPos off = getBoundReceiverPos(player.getOffhandItem(), level);
        return stationPos.equals(off);
    }

    /**
     * Remaps any bound FPV headsets held in player inventories when Sable moves a station block
     * into or out of a SubLevel, so existing bindings remain valid across assembly/disassembly.
     */
    public static void remapBoundStation(ServerLevel level, BlockPos oldPos, BlockPos newPos) {
        if (level == null || oldPos == null || newPos == null || oldPos.equals(newPos)) {
            return;
        }
        String dim = level.dimension().location().toString();
        long oldLong = oldPos.asLong();
        long newLong = newPos.asLong();
        for (ServerPlayer player : level.players()) {
            var inv = player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack stack = inv.getItem(i);
                if (stack.isEmpty() || !(stack.getItem() instanceof FpvHeadsetItem)) {
                    continue;
                }
                CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
                if (customData == null) {
                    continue;
                }
                CompoundTag tag = customData.copyTag();
                if (tag.contains(TAG_BOUND_POS)
                        && tag.getLong(TAG_BOUND_POS) == oldLong
                        && dim.equals(tag.getString(TAG_BOUND_DIM))) {
                    CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putLong(TAG_BOUND_POS, newLong));
                }
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains(TAG_BOUND_POS)) {
                BlockPos pos = BlockPos.of(tag.getLong(TAG_BOUND_POS));
                tooltipComponents.add(Component.translatable("tooltip.create_distant_communications.headset.bound",
                        pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GREEN));
                return;
            }
        }
        tooltipComponents.add(Component.translatable("tooltip.create_distant_communications.headset.unbound")
                .withStyle(ChatFormatting.GRAY));
    }
}
