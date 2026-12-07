package kz.ffloppa.create_distant_communications.blocks.base;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

public interface ITieredAnalogBlock {
    AnalogTier getTier();

    default void appendTierTooltip(List<Component> tooltip) {
        AnalogTier tier = getTier();
        tooltip.add(Component.literal("Tier: " + tier.getDisplayName()).withStyle(tier.getColor()));
        tooltip.add(Component.literal(String.format("Range: %dm | Storm Shield: %d%%",
                Math.round(tier.getMaxRange()), Math.round(tier.getWeatherShielding() * 100f)))
                .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal(String.format("Power: %.0f \u03A9 (min %.2f A)",
                tier.getResistance(), tier.getMinCurrent()))
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
