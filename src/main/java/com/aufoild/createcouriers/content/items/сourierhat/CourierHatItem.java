package com.aufoild.createcouriers.content.items.сourierhat;

import com.aufoild.createcouriers.CPDataComponents;
import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.network.CourierHatEntry;
import com.aufoild.createcouriers.content.network.CourierLinkedBehaviour;
import com.aufoild.createcouriers.content.network.CouriersNetwork;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

public class CourierHatItem extends Item implements Equipable {
    public CourierHatItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(CPDataComponents.NETWORK_ID.get()) || super.isFoil(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();

        if (player != null) {
            CourierLinkedBehaviour target = BlockEntityBehaviour.get(level, pos, CourierLinkedBehaviour.TYPE);
            if (target != null && target.networkId != null) {
                if (!level.isClientSide()) {
                    if (!target.mayInteract(player)) {
                        player.displayClientMessage(CreateLang.translate("logistically_linked.protected")
                                .style(ChatFormatting.RED)
                                .component(), true);
                        return InteractionResult.FAIL;
                    }

                    unregisterHat(stack);

                    UUID newHatId = UUID.randomUUID();
                    stack.set(CPDataComponents.NETWORK_ID.get(), target.networkId);
                    stack.set(CPDataComponents.HAT_ID.get(), newHatId);

                    CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(target.networkId);
                    if (network != null) {
                        network.hats.put(newHatId, new CourierHatEntry(newHatId));
                        CreateCouriers.COURIERS.markDirty();
                    }

                    player.displayClientMessage(CreateLang.translateDirect("logistically_linked.connected"), true);
//                    player.displayClientMessage(Component.translatable("message.createcouriers.hat_bound").withStyle(ChatFormatting.GOLD), true);
//                    level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof Mob mob && mob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            if (!player.level().isClientSide()) {
                ItemStack hatCopy = stack.copyWithCount(1);
                mob.setItemSlot(EquipmentSlot.HEAD, hatCopy);
                mob.setDropChance(EquipmentSlot.HEAD, 1.0f);
                mob.setPersistenceRequired();
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                player.level().playSound(null, mob.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.0f, 1.0f);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide());
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    public static void unregisterHat(ItemStack stack) {
        UUID netId = stack.get(CPDataComponents.NETWORK_ID.get());
        UUID hatId = stack.get(CPDataComponents.HAT_ID.get());
        if (netId != null && hatId != null) {
            CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
            if (network != null) {
                network.hats.remove(hatId);
                network.activeDeliveries.values().removeIf(task -> task.hatId.equals(hatId));
                CreateCouriers.COURIERS.markDirty();
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (stack.has(CPDataComponents.NETWORK_ID.get())) {
            CreateLang.translate("logistically_linked.tooltip")
                    .style(ChatFormatting.GOLD)
                    .addTo(tooltip);

            CreateLang.translate("logistically_linked.tooltip_clear")
                    .style(ChatFormatting.GRAY)
                    .addTo(tooltip);
        }
    }
}
