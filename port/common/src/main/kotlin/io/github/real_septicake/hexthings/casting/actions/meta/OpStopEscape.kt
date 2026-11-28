package io.github.real_septicake.hexthings.casting.actions.meta

import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.OperationResult
import at.petrak.hexcasting.api.casting.eval.ParenthesizedOperationResult
import at.petrak.hexcasting.api.casting.eval.ResolvedPatternType
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapNeedsParens
import io.github.real_septicake.hexthings.HexthingsBindings

object OpStopEscape : Action {
    override fun operate(
        env: CastingEnvironment,
        image: CastingImage,
        continuation: SpellContinuation
    ): OperationResult {
        throw MishapNeedsParens()
    }

    override fun operateInParens(
        env: CastingEnvironment,
        image: CastingImage,
        continuation: SpellContinuation,
        thisIota: Iota
    ): ParenthesizedOperationResult {
        val depth = HexthingsBindings.depth()
        val components = image.components + (HexthingsBindings.previousImage() to image) +
            (depth to ((image.getComponent(depth) ?: 0) + 1))
        val image = CastingImage().copy(components = components)
        return ParenthesizedOperationResult(image, emptyList(), SpellContinuation.Done, HexthingsBindings.normalSound(), ResolvedPatternType.EVALUATED)
    }
}