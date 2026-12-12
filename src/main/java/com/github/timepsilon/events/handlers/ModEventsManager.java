package com.github.timepsilon.events.handlers;

import com.github.timepsilon.Core;
import com.github.timepsilon.datamaps.DataMaps;
import com.github.timepsilon.entity.ModEntities;
import com.github.timepsilon.entity.custom.DebtCollectorEntity;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

@EventBusSubscriber(modid = Core.MODID)
public class ModEventsManager {

    // Data Maps
    @SubscribeEvent // on the mod event bus
    public static void registerDataMapTypes(RegisterDataMapTypesEvent event) {
        event.register(DataMaps.SCT_MAP);
        Core.LOGGER.info("Registered SCT Map");
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.DEBT_COLLECTOR.get(), DebtCollectorEntity.createAttributes().build());
    }
}
