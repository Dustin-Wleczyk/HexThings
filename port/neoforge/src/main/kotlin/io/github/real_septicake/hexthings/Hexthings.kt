package io.github.real_septicake.hexthings

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import io.github.real_septicake.hexthings.registry.HexthingsActions
import io.github.real_septicake.hexthings.registry.HexthingsArithmetics
import io.github.real_septicake.hexthings.registry.HexthingsIotas
import io.github.real_septicake.hexthings.registry.HexthingsSpecialHandlers

object Hexthings {
    lateinit var modBus: net.neoforged.bus.api.IEventBus
    const val MODID = HexthingsBindings.MOD_ID

    @JvmField
    val LOGGER: Logger = LogManager.getLogger(MODID)

    @JvmStatic
    fun id(path: String) = HexthingsBindings.id(path)

    fun init() {
        initRegistries(
            HexthingsActions,
            HexthingsSpecialHandlers,
            HexthingsIotas,
            HexthingsArithmetics
        )
    }

    fun initServer() {
    }
}
