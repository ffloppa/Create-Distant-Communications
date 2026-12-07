package kz.ffloppa.create_distant_communications;

import com.simibubi.create.foundation.data.CreateRegistrate;
import kz.ffloppa.create_distant_communications.blocks.BlocksRegister;
import kz.ffloppa.create_distant_communications.entities.EntitiesRegister;
import kz.ffloppa.create_distant_communications.items.ItemsRegister;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

import java.util.logging.Logger;

@Mod(Create_distant_communications.MODID)
public class Create_distant_communications {

    public final static String MODID = "create_distant_communications";

    public final static CreateRegistrate REGISTRATE = CreateRegistrate.create(MODID);

    public final static Logger LOGGER = Logger.getLogger("CreateDC");

    public Create_distant_communications(IEventBus modEventBus, ModContainer modContainer) {
        BlocksRegister.register(modEventBus);
        ItemsRegister.register(modEventBus);
        EntitiesRegister.register(modEventBus);
    }
}
