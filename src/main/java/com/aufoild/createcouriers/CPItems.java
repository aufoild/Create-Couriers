package com.aufoild.createcouriers;

import com.aufoild.createcouriers.content.equipment.сourierhat.CourierHatItem;
import com.simibubi.create.foundation.data.AssetLookup;
import com.tterrag.registrate.util.entry.ItemEntry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.Unbreakable;

import static com.aufoild.createcouriers.CreateCouriers.REGISTRATE;

public class CPItems {
    public static final ItemEntry<CourierHatItem> COURIER_HAT = REGISTRATE.item("courier_hat", CourierHatItem::new)
            .properties(p -> p.stacksTo(1))
            .properties(p -> p.component(DataComponents.UNBREAKABLE, new Unbreakable(false)))
            .model(AssetLookup.itemModelWithPartials())
            .register();

    public static void register() {
    }
}