package io.github.real_septicake.hexthings.registry

import at.petrak.hexcasting.api.casting.castables.SpecialHandler
import at.petrak.hexcasting.api.HexRegistries
import at.petrak.hexcasting.api.HexAPI
import io.github.real_septicake.hexthings.casting.actions.SpecialHandlerNoOp

object HexthingsSpecialHandlers : HexthingsRegistrar<SpecialHandler.Factory<*>>(
    HexRegistries.SPECIAL_HANDLER,
    { at.petrak.hexcasting.common.lib.hex.HexSpecialHandlers.REGISTRY }
) {
    var NO_OP = register("noop") {
        SpecialHandlerNoOp.Factory()
    }
}