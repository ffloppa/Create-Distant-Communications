package kz.ffloppa.create_distant_communications.blocks;

import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.foundation.data.BlockStateGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import kz.ffloppa.create_distant_communications.Create_distant_communications;
import kz.ffloppa.create_distant_communications.blocks.analog.*;
import kz.ffloppa.create_distant_communications.blocks.base.AnalogTier;
import kz.ffloppa.create_distant_communications.items.ItemsRegister;
import kz.ffloppa.create_distant_communications.utils.ResistanceProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.patryk3211.powergrid.config.ResistanceValues;

import static kz.ffloppa.create_distant_communications.Create_distant_communications.REGISTRATE;

public class BlocksRegister {
    private static final ResistanceProvider resistanceProvider = new ResistanceProvider();

    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Create_distant_communications.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATIVE_TAB =
            CREATIVE_TABS.register("creative_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable(String.format("itemGroup.%s.creative_tab", Create_distant_communications.MODID)))
                    .icon(() -> new ItemStack(BlocksRegister.ANALOG_BROADCASTER_B.asItem()))
                    .build());

    static {
        REGISTRATE.defaultCreativeTab(CREATIVE_TAB.getKey());
    }

    private static <T extends Block> BlockEntry<T> registerTieredAxisBlock(
            String id, NonNullFunction<BlockBehaviour.Properties, T> factory, AnalogTier tier, double stressImpact) {
        return REGISTRATE
                .block(id, factory)
                .initialProperties(SharedProperties::stone)
                .properties(p -> applyTierProperties(p, tier))
                .blockstate(BlockStateGen.horizontalAxisBlockProvider(true))
                .onRegister(block -> {
                    if (stressImpact > 0) {
                        BlockStressValues.IMPACTS.register(block, () -> stressImpact);
                    }
                    resistanceProvider.add(block, tier::getResistance);
                })
                .item()
                .build()
                .register();
    }

    private static <T extends Block> BlockEntry<T> registerTieredFacingBlock(
            String id, NonNullFunction<BlockBehaviour.Properties, T> factory, AnalogTier tier) {
        return REGISTRATE
                .block(id, factory)
                .initialProperties(SharedProperties::stone)
                .properties(p -> applyTierProperties(p, tier))
                .blockstate(BlockStateGen.horizontalBlockProvider(true))
                .onRegister(block -> resistanceProvider.add(block, tier::getResistance))
                .item()
                .build()
                .register();
    }

    private static BlockBehaviour.Properties applyTierProperties(BlockBehaviour.Properties p, AnalogTier tier) {
        return switch (tier) {
            case WOOD -> p.sound(SoundType.WOOD).strength(2.0f, 3.0f);
            case IRON -> p.sound(SoundType.METAL).strength(4.5f, 6.0f);
            case DIAMOND -> p.sound(SoundType.METAL).strength(6.5f, 12.0f);
        };
    }

    // TIER 1: WOOD
    public static final BlockEntry<AnalogSignalBroadcasterBlock.Wood> WOOD_ANALOG_BROADCASTER_B =
            registerTieredAxisBlock("wood_analog_signal_broadcaster_block", AnalogSignalBroadcasterBlock.Wood::new, AnalogTier.WOOD, 50.0);

    public static final BlockEntry<AnalogSignalProcessorBlock.Wood> WOOD_ANALOG_PROCESSOR_B =
            registerTieredAxisBlock("wood_analog_signal_processor_block", AnalogSignalProcessorBlock.Wood::new, AnalogTier.WOOD, 50.0);

    public static final BlockEntry<AnalogSignalSenderBlock.Wood> WOOD_ANALOG_SENDER_B =
            registerTieredAxisBlock("wood_analog_signal_sender_block", AnalogSignalSenderBlock.Wood::new, AnalogTier.WOOD, 50.0);

    public static final BlockEntry<AnalogSignalRecieverBlock.Wood> WOOD_ANALOG_RECIEVER_B =
            registerTieredAxisBlock("wood_analog_signal_reciever_block", AnalogSignalRecieverBlock.Wood::new, AnalogTier.WOOD, 50.0);

    public static final BlockEntry<AnalogCameraBlock.Wood> WOOD_ANALOG_CAMERA_B =
            registerTieredFacingBlock("wood_analog_camera_block", AnalogCameraBlock.Wood::new, AnalogTier.WOOD);

    public static final BlockEntry<AnalogMonitorBlock.Wood> WOOD_ANALOG_MONITOR_B =
            registerTieredFacingBlock("wood_analog_monitor_block", AnalogMonitorBlock.Wood::new, AnalogTier.WOOD);

    // TIER 2: IRON (preserves existing registry IDs for compatibility)
    public static final BlockEntry<AnalogSignalBroadcasterBlock> ANALOG_BROADCASTER_B =
            registerTieredAxisBlock("analog_signal_broadcaster_block", AnalogSignalBroadcasterBlock::new, AnalogTier.IRON, 100.0);

    public static final BlockEntry<AnalogSignalProcessorBlock> ANALOG_PROCESSOR_B =
            registerTieredAxisBlock("analog_signal_processor_block", AnalogSignalProcessorBlock::new, AnalogTier.IRON, 100.0);

    public static final BlockEntry<AnalogSignalSenderBlock> ANALOG_SENDER_B =
            registerTieredAxisBlock("analog_signal_sender_block", AnalogSignalSenderBlock::new, AnalogTier.IRON, 100.0);

    public static final BlockEntry<AnalogSignalRecieverBlock> ANALOG_RECIEVER_B =
            registerTieredAxisBlock("analog_signal_reciever_block", AnalogSignalRecieverBlock::new, AnalogTier.IRON, 100.0);

    public static final BlockEntry<AnalogCameraBlock> ANALOG_CAMERA_B =
            registerTieredFacingBlock("analog_camera_block", AnalogCameraBlock::new, AnalogTier.IRON);

    public static final BlockEntry<AnalogMonitorBlock> ANALOG_MONITOR_B =
            registerTieredFacingBlock("analog_monitor_block", AnalogMonitorBlock::new, AnalogTier.IRON);

    // TIER 3: DIAMOND
    public static final BlockEntry<AnalogSignalBroadcasterBlock.Diamond> DIAMOND_ANALOG_BROADCASTER_B =
            registerTieredAxisBlock("diamond_analog_signal_broadcaster_block", AnalogSignalBroadcasterBlock.Diamond::new, AnalogTier.DIAMOND, 150.0);

    public static final BlockEntry<AnalogSignalProcessorBlock.Diamond> DIAMOND_ANALOG_PROCESSOR_B =
            registerTieredAxisBlock("diamond_analog_signal_processor_block", AnalogSignalProcessorBlock.Diamond::new, AnalogTier.DIAMOND, 150.0);

    public static final BlockEntry<AnalogSignalSenderBlock.Diamond> DIAMOND_ANALOG_SENDER_B =
            registerTieredAxisBlock("diamond_analog_signal_sender_block", AnalogSignalSenderBlock.Diamond::new, AnalogTier.DIAMOND, 150.0);

    public static final BlockEntry<AnalogSignalRecieverBlock.Diamond> DIAMOND_ANALOG_RECIEVER_B =
            registerTieredAxisBlock("diamond_analog_signal_reciever_block", AnalogSignalRecieverBlock.Diamond::new, AnalogTier.DIAMOND, 150.0);

    public static final BlockEntry<AnalogCameraBlock.Diamond> DIAMOND_ANALOG_CAMERA_B =
            registerTieredFacingBlock("diamond_analog_camera_block", AnalogCameraBlock.Diamond::new, AnalogTier.DIAMOND);

    public static final BlockEntry<AnalogMonitorBlock.Diamond> DIAMOND_ANALOG_MONITOR_B =
            registerTieredFacingBlock("diamond_analog_monitor_block", AnalogMonitorBlock.Diamond::new, AnalogTier.DIAMOND);

    // BLOCK ENTITIES (shared across all 3 tiers)
    public static final BlockEntityEntry<AnalogSignalBroadcaster> ANALOG_BROADCASTER_BE = REGISTRATE
            .blockEntity("analog_signal_broadcaster_be", AnalogSignalBroadcaster::new)
            .validBlocks(WOOD_ANALOG_BROADCASTER_B, ANALOG_BROADCASTER_B, DIAMOND_ANALOG_BROADCASTER_B)
            .register();

    public static final BlockEntityEntry<AnalogSignalProcessor> ANALOG_PROCESSOR_BE = REGISTRATE
            .blockEntity("analog_signal_processor_be", AnalogSignalProcessor::new)
            .validBlocks(WOOD_ANALOG_PROCESSOR_B, ANALOG_PROCESSOR_B, DIAMOND_ANALOG_PROCESSOR_B)
            .register();

    public static final BlockEntityEntry<AnalogSignalSender> ANALOG_SENDER_BE = REGISTRATE
            .blockEntity("analog_signal_sender_be", AnalogSignalSender::new)
            .validBlocks(WOOD_ANALOG_SENDER_B, ANALOG_SENDER_B, DIAMOND_ANALOG_SENDER_B)
            .register();

    public static final BlockEntityEntry<AnalogSignalReciever> ANALOG_RECIEVER_BE = REGISTRATE
            .blockEntity("analog_signal_reciever_be", AnalogSignalReciever::new)
            .validBlocks(WOOD_ANALOG_RECIEVER_B, ANALOG_RECIEVER_B, DIAMOND_ANALOG_RECIEVER_B)
            .register();

    public static final BlockEntityEntry<AnalogCamera> ANALOG_CAMERA_BE = REGISTRATE
            .blockEntity("analog_camera_be", AnalogCamera::new)
            .validBlocks(WOOD_ANALOG_CAMERA_B, ANALOG_CAMERA_B, DIAMOND_ANALOG_CAMERA_B)
            .register();

    public static final BlockEntityEntry<AnalogMonitor> ANALOG_MONITOR_BE = REGISTRATE
            .blockEntity("analog_monitor_be", AnalogMonitor::new)
            .validBlocks(WOOD_ANALOG_MONITOR_B, ANALOG_MONITOR_B, DIAMOND_ANALOG_MONITOR_B)
            .register();

    public static void register(IEventBus bus) {
        ItemsRegister.init();
        CREATIVE_TABS.register(bus);
        REGISTRATE.registerEventListeners(bus);
        ResistanceValues.register(resistanceProvider);
    }
}
