package com.aufoild.createcouriers;

import com.aufoild.createcouriers.content.blocks.addressregistry.AddressRegistryBlock;
import com.aufoild.createcouriers.content.blocks.courierticker.CourierTickerBlock;
import com.aufoild.createcouriers.content.blocks.mailbox.MailboxBlock;
import com.aufoild.createcouriers.content.network.CourierLinkedBlockItem;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.minecraft.world.level.block.SoundType;

import static com.simibubi.create.foundation.data.TagGen.axeOrPickaxe;
import static com.aufoild.createcouriers.CreateCouriers.REGISTRATE;
import static com.simibubi.create.foundation.data.TagGen.axeOnly;

public class CPBlocks {
    public static final BlockEntry<CourierTickerBlock> COURIER_TICKER =
            REGISTRATE.block("courier_ticker", CourierTickerBlock::new)
                .initialProperties(SharedProperties::softMetal)
                .properties(p -> p.sound(SoundType.GLASS))
                .transform(axeOrPickaxe())
                .item(CourierLinkedBlockItem::new)
                .build()
                .register();

    public static final BlockEntry<AddressRegistryBlock> ADDRESS_REGISTRY =
            REGISTRATE.block("address_registry", AddressRegistryBlock::new)
                .item(CourierLinkedBlockItem::new)
                .build()
                .register();

    public static final BlockEntry<MailboxBlock> PACKAGE_MAILBOX =
            REGISTRATE.block("package_mailbox", MailboxBlock::new)
                    .initialProperties(SharedProperties::wooden)
                    .item(CourierLinkedBlockItem::new)
                    .build()
                    .transform(axeOnly())
                    .register();

    public static void register() {
    }
}
