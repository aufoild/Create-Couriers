package com.aufoild.createcouriers;

import com.aufoild.createcouriers.content.items.сourierhat.CourierHatItem;
import com.simibubi.create.foundation.data.AssetLookup;
import com.tterrag.registrate.util.entry.ItemEntry;
import net.minecraft.world.item.Item;

import static com.aufoild.createcouriers.CreateCouriers.REGISTRATE;

public class CPItems {
    public static final ItemEntry<CourierHatItem> COURIER_HAT = REGISTRATE.item("courier_hat", CourierHatItem::new)
            .properties(p -> p.stacksTo(1))
            .register();

    public static void register() {
    }
}