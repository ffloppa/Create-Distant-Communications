package kz.ffloppa.create_distant_communications.items;

import com.tterrag.registrate.util.entry.ItemEntry;
import net.neoforged.bus.api.IEventBus;

import static kz.ffloppa.create_distant_communications.Create_distant_communications.REGISTRATE;

public class ItemsRegister {
    public static final ItemEntry<FpvHeadsetItem> FPV_HEADSET = REGISTRATE
            .item("fpv_headset", FpvHeadsetItem::new)
            .register();

    public static void init() {
        // Forces class initialization before REGISTRATE.registerEventListeners(bus)
    }

    public static void register(IEventBus bus) {
        init();
    }
}
