package com.aufoild.createcouriers.content.entity;

import com.aufoild.createcouriers.content.network.CourierHatEntry;
import com.aufoild.createcouriers.content.network.CouriersNetwork;
import com.aufoild.createcouriers.content.network.DeliveryState;
import com.aufoild.createcouriers.content.network.DeliveryTask;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public class CatCourierGoal extends CourierDeliveryGoal {
    private static final int GIFT_CHANCE = 30;

    public CatCourierGoal(PathfinderMob mob) { super(mob);}

    @Override
    protected void completeTask(MinecraftServer server, CouriersNetwork network, CourierHatEntry entry, DeliveryTask task) {
        if (task.state == DeliveryState.DELIVERING && mob instanceof Cat mob) {
            if (task.targetPlayer != null && mob.level() instanceof ServerLevel level) {
                if (level.random.nextInt(100) <= GIFT_CHANCE) {
                    Entity target = CouriersNetwork.findEntityByUuid(server, task.targetPlayer);

                    if (target instanceof Player player) {
                        giveMorningGift(level, player);
                    }
                }
            }
        }
        super.completeTask(server, network, entry, task);
    }

    private void giveMorningGift(ServerLevel level, Player player) {
        LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.CAT_MORNING_GIFT);
        LootParams lootParams = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, mob.position())
                .withParameter(LootContextParams.THIS_ENTITY, mob)
                .create(LootContextParamSets.GIFT);

        for (ItemStack gift : lootTable.getRandomItems(lootParams)) {
            double x = mob.getX() - Mth.sin(mob.yBodyRot * ((float) Math.PI / 180F));
            double y = mob.getY();
            double z = mob.getZ() + Mth.cos(mob.yBodyRot * ((float) Math.PI / 180F));
            ItemEntity itemEntity = new ItemEntity(level, x, y, z, gift);
            level.addFreshEntity(itemEntity);
        }

        level.playSound(null, mob.blockPosition(), SoundEvents.CAT_PURREOW, SoundSource.NEUTRAL, 1.0f, 1.0f);
    }
}
