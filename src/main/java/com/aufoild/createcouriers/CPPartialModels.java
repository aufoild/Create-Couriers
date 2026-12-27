package com.aufoild.createcouriers;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

public class CPPartialModels{
    public static final PartialModel

        COURIER_HAT = entity("courier_hat");


    private static PartialModel entity(String path) {
        return PartialModel.of(CreateCouriers.asResource("entity/" + path));
    }

    public static void init() {

    }
}
