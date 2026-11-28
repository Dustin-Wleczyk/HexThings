package io.github.real_septicake.hexthings.casting.actions.meta

import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.OperationResult
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation
import io.github.real_septicake.hexthings.HexthingsBindings
import io.github.real_septicake.hexthings.casting.mishaps.MishapInvalidUnquote

object OpResumeEscape : Action {
    override fun operate(
        env: CastingEnvironment,
        image: CastingImage,
        continuation: SpellContinuation
    ): OperationResult {
        val stack = image.stack.toMutableList()
        val prevImage = image.getComponent(HexthingsBindings.previousImage()) ?: throw MishapInvalidUnquote()
        val newParens = prevImage.parenthesized.toMutableList()
        newParens.addAll(stack.map { CastingImage.ParenthesizedIota(it, false) })
        val newPrevImage = prevImage.copy(parenthesized = at.petrak.hexcasting.api.utils.TreeList.from(newParens), opsConsumed = prevImage.opsConsumed + image.opsConsumed)
        return OperationResult(newPrevImage, listOf(), continuation, HexthingsBindings.thothSound())
    }
}