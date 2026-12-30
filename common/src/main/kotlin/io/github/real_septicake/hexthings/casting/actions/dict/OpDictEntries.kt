package io.github.real_septicake.hexthings.casting.actions.dict

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import io.github.real_septicake.hexthings.getDict

object OpDictEntries : ConstMediaAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val map = args.getDict(0, argc)
        val list = mutableListOf<Iota>()
        for(entry in map.map) {
            list += ListIota(listOf(map.deserial.getValue(entry.key), entry.value))
        }
        return listOf(ListIota(list))
    }
}