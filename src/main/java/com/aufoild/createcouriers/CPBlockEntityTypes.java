package com.aufoild.createcouriers;

import com.aufoild.createcouriers.content.blocks.addressregistry.AddressRegistryBlockEntity;
import com.aufoild.createcouriers.content.blocks.courierticker.CourierTickerBlockEntity;
import com.aufoild.createcouriers.content.blocks.mailbox.MailboxBlockEntity;
import com.aufoild.createcouriers.content.blocks.mailbox.MailboxRenderer;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

import static com.aufoild.createcouriers.CreateCouriers.REGISTRATE;

public class CPBlockEntityTypes {
    public static final BlockEntityEntry<CourierTickerBlockEntity> COURIER_TICKER = REGISTRATE
            .blockEntity("courier_ticker", CourierTickerBlockEntity::new)
            .validBlocks(CPBlocks.COURIER_TICKER)
            .register();

    public static final BlockEntityEntry<AddressRegistryBlockEntity> ADDRESS_REGISTRY = REGISTRATE
            .blockEntity("address_registry", AddressRegistryBlockEntity::new)
            .validBlocks(CPBlocks.ADDRESS_REGISTRY)
            .register();

    public static final BlockEntityEntry<MailboxBlockEntity> PACKAGE_MAILBOX = REGISTRATE
            .blockEntity("package_mailbox", MailboxBlockEntity::new)
            .validBlocks(CPBlocks.PACKAGE_MAILBOX)
            .renderer(() -> MailboxRenderer::new)
            .register();

    public static void register() {
    }
}
