package io.github.real_septicake.hexthings.casting.actions.list

import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.asActionResult
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.getPositiveIntUnder
import at.petrak.hexcasting.api.casting.iota.Iota

object OpFlatInsert : ConstMediaAction {
    override val argc = 3

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val list = args.getList(0, argc).toMutableList()
        val idx = args.getPositiveIntUnder(1, list.size, argc)
        val iotas = args.getList(2, argc).toMutableList()
        list.removeAt(idx)
        while(iotas.isNotEmpty()) {
            val iota = iotas.removeLast()
            list.add(idx, iota)
        }
        return listOf(ListIota(list))
    }
}