package kz.ffloppa.create_distant_communications.utils;

import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import org.patryk3211.powergrid.config.ResistanceValues;

import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleSupplier;

public class ResistanceProvider implements ResistanceValues.Provider {
    private final Map<Block, DoubleSupplier> blocks = new HashMap<>();

    @Override
    public @Nullable DoubleSupplier get(Block block) {
        return blocks.get(block);
    }

    @Override
    public @Nullable DoubleSupplier get(Block block, String s) {
        return blocks.get(block);
    }

    public void add(Block block, DoubleSupplier supplier) {
        blocks.putIfAbsent(block, supplier);
    }
}
