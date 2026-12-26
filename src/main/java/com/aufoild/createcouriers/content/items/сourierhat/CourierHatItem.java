package com.aufoild.createcouriers.content.items.сourierhat;

import com.aufoild.createcouriers.CreateCouriers;
import com.aufoild.createcouriers.content.network.CourierHatEntry;
import com.aufoild.createcouriers.content.network.CourierLinkedBehaviour;
import com.aufoild.createcouriers.content.network.CouriersNetwork;
import com.aufoild.createcouriers.content.network.HatStatus;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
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
        return getNetworkId(stack) != null;
    }

    @Nullable
    public static UUID getNetworkId(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.hasUUID("NetworkId") ? tag.getUUID("NetworkId") : null;
    }

    @Nullable
    public static UUID getHatId(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.hasUUID("HatId") ? tag.getUUID("HatId") : null;
    }
//
//    public static boolean isBound(ItemStack stack, Level level) {
//        UUID netId = getNetworkId(stack);
//        if (netId == null)
//            return false;
//
//        if (!level.isClientSide()) {
//            if (!CreateCouriers.COURIERS.couriersNetworks.containsKey(netId)) {
//                clearBindingData(stack);
//                return false;
//            }
//            return true;
//        }
//
//        return true;
//    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();

        if (player == null)
            return InteractionResult.FAIL;

        CourierLinkedBehaviour link = BlockEntityBehaviour.get(level, pos, CourierLinkedBehaviour.TYPE);
        if (link != null && link.networkId != null) {
            if (level.isClientSide)
                return InteractionResult.SUCCESS;
            if (!link.mayInteractMessage(player))
                return InteractionResult.SUCCESS;

            unregisterHat(stack);

            UUID newHatId = UUID.randomUUID();
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            tag.putUUID("NetworkId", link.networkId);
            tag.putUUID("HatId", newHatId);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

            CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(link.networkId);
            if (network != null) {
                network.hats.put(newHatId, new CourierHatEntry(newHatId));
                CreateCouriers.COURIERS.markDirty();
            }

            player.displayClientMessage(CreateLang.translateDirect("logistically_linked.tuned"), true);
            return InteractionResult.SUCCESS;
        }

        return super.useOn(context);
    }

    public static CourierHatEntry ensureRegistered(ItemStack stack, LivingEntity wearer) {
        UUID netId = getNetworkId(stack);
        if (netId == null)
            return null;

        CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
        if (network == null) {
            clearBindingData(stack);
            return null;
        }

        UUID hatId = getHatId(stack);
        CourierHatEntry existing = (hatId != null) ? network.hats.get(hatId) : null;

        if (existing == null || (existing.wearerUuid != null && !existing.wearerUuid.equals(wearer.getUUID()))) {
            UUID newHatId = UUID.randomUUID();
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            tag.putUUID("HatId", newHatId);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

            existing = new CourierHatEntry(newHatId);
            network.hats.put(newHatId, existing);
        }

        existing.wearerUuid = wearer.getUUID();
        existing.wearerTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(wearer.getType()).toString();
        existing.lastKnownPos = GlobalPos.of(wearer.level().dimension(), wearer.blockPosition());
        if (existing.currentTaskId == null) {
            existing.status = HatStatus.WAITING;
        }

        CreateCouriers.COURIERS.markDirty();
        return existing;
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
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide());
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    public static void unregisterHat(ItemStack stack) {
        UUID netId = getNetworkId(stack);
        UUID hatId = getHatId(stack);
        if (netId == null || hatId == null)
            return;

        CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
        if (network != null) {
            network.hats.remove(hatId);
            network.activeDeliveries.values().removeIf(task -> hatId.equals(task.hatId));
            CreateCouriers.COURIERS.markDirty();
        }
    }

    public static void clearBindingData(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.remove("NetworkId");
        tag.remove("HatId");
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    @Override
    public void onDestroyed(ItemEntity itemEntity, DamageSource damageSource) {
        if (!itemEntity.level().isClientSide()) {
            unregisterHat(itemEntity.getItem());
        }
        super.onDestroyed(itemEntity, damageSource);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext tooltipContext,
                                @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, tooltipContext, tooltipComponents, tooltipFlag);

        if (getNetworkId(stack) == null)
            return;

        CreateLang.translate("logistically_linked.tooltip")
                .style(ChatFormatting.GOLD)
                .addTo(tooltipComponents);

        CreateLang.translate("logistically_linked.tooltip_clear")
                .style(ChatFormatting.GRAY)
                .addTo(tooltipComponents);
    }

    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity().level().isClientSide())
            return;

        for (net.minecraft.world.inventory.Slot slot : event.getContainer().slots) {
            ItemStack stack = slot.getItem();
            if (stack.getItem() instanceof CourierHatItem) {
                UUID netId = CourierHatItem.getNetworkId(stack);
                if (netId != null && !CreateCouriers.COURIERS.couriersNetworks.containsKey(netId)) {
                    CourierHatItem.clearBindingData(stack);
                    slot.setChanged();
                }
            }
        }
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide())
            return;

        if (event.getEntity() instanceof LivingEntity living) {
            ItemStack head = living.getItemBySlot(EquipmentSlot.HEAD);
            if (head.getItem() instanceof CourierHatItem) {
                CourierHatEntry entry = CourierHatItem.ensureRegistered(head, living);
                if (entry == null) {
                    living.setItemSlot(EquipmentSlot.HEAD, head);
                }
            }
        }
    }

    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide())
            return;

        if (event.getEntity() instanceof ItemEntity itemEntity) {
            ItemStack stack = itemEntity.getItem();
            if (stack.getItem() instanceof CourierHatItem) {
                Entity.RemovalReason reason = itemEntity.getRemovalReason();
                if (reason == Entity.RemovalReason.KILLED || reason == Entity.RemovalReason.DISCARDED) {
                    CourierHatItem.unregisterHat(stack);
                }
            }
        }
    }

    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot() != EquipmentSlot.HEAD || event.getEntity().level().isClientSide())
            return;

        LivingEntity entity = event.getEntity();

        ItemStack from = event.getFrom();
        if (from.getItem() instanceof CourierHatItem) {
            UUID netId = CourierHatItem.getNetworkId(from);
            UUID hatId = CourierHatItem.getHatId(from);
            if (netId != null && hatId != null) {
                CouriersNetwork network = CreateCouriers.COURIERS.couriersNetworks.get(netId);
                if (network != null && network.hats.containsKey(hatId)) {
                    CourierHatEntry entry = network.hats.get(hatId);
                    entry.wearerUuid = null;
                    entry.status = HatStatus.IDLE;
                    CreateCouriers.COURIERS.markDirty();
                }
            }
        }

        ItemStack to = event.getTo();
        if (to.getItem() instanceof CourierHatItem) {
            CourierHatEntry entry = CourierHatItem.ensureRegistered(to, entity);
            if (entry == null) {
                entity.setItemSlot(EquipmentSlot.HEAD, to);
            }
        }
    }
}
