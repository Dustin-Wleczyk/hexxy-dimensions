package net.walksanator.hexdim.mishap

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.common.lib.HexItems
import net.minecraft.network.chat.Component
import net.minecraft.world.item.DyeColor
import net.minecraft.util.Util

class MishapInvalidEnv : Mishap() {
    override fun accentColor(ctx: CastingEnvironment, errorCtx: Context): FrozenPigment = FrozenPigment(
        HexItems.DYE_PIGMENTS[DyeColor.LIGHT_GRAY]!!.get().defaultInstance, Util.NIL_UUID
    )

    override fun errorMessage(ctx: CastingEnvironment, errorCtx: Context): Component? = Component.translatable(
        "hexdim.mishap.invalidenv"
    )

    override fun execute(env: CastingEnvironment, errorCtx: Context, stack: at.petrak.hexcasting.api.utils.TreeList<Iota>):at.petrak.hexcasting.api.utils.TreeList<Iota> {
        return stack
    }
}
