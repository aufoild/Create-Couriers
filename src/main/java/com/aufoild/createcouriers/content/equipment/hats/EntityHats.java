package com.aufoild.createcouriers.content.equipment.hats;

import com.aufoild.createcouriers.CPItems;
import com.aufoild.createcouriers.CPPartialModels;
import com.aufoild.createcouriers.content.blocks.courierticker.CourierTickerBlock;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class EntityHats {
    @Nullable
    public static PartialModel getHatFor(LivingEntity entity) {
        if (entity == null)
            return null;

        ItemStack headItem = entity.getItemBySlot(EquipmentSlot.HEAD);

        if (headItem.getItem() == CPItems.COURIER_HAT.get()){
            return CPPartialModels.COURIER_HAT;
        }

        if (!entity.isPassenger())
            return null;
        if (!(entity.getVehicle() instanceof SeatEntity cce))
            return null;

        int stations = 0;
        Level level = entity.level();
        BlockPos pos = entity.blockPosition();
        PartialModel hat = null;

        for (Direction d : Iterate.horizontalDirections) {
            for (int y : Iterate.zeroAndOne) {
                if (!(level.getBlockState(pos.relative(d)
                                .above(y))
                        .getBlock() instanceof CourierTickerBlock lw))
                    continue;
                PartialModel hatOfStation = lw.getHat(level, pos, entity);
                if (hatOfStation == null)
                    continue;
                hat = hatOfStation;
                stations++;
            }
        }

        if (stations == 1)
            return hat;

        return null;


    }
}
