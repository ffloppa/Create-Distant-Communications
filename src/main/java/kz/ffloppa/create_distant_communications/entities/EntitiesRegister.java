package kz.ffloppa.create_distant_communications.entities;

import kz.ffloppa.create_distant_communications.Create_distant_communications;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class EntitiesRegister {
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Create_distant_communications.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<InvisibleCameraEntity>> INVISIBLE_CAMERA =
            ENTITIES.register("invisible_camera",
                    () -> EntityType.Builder.of(InvisibleCameraEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(32)
                            .updateInterval(20)
                            .build("invisible_camera"));

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }
}
