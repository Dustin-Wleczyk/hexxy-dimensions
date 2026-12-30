package net.walksanator.hexdim.blocks

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.core.BlockPos
import net.neoforged.neoforge.event.level.block.BreakBlockEvent
import net.walksanator.hexdim.casting.HexBreakBlockAware
import net.walksanator.hexdim.patterns.dim.OpBanish

class SkyboxBlock(settings: net.minecraft.world.level.block.state.BlockBehaviour.Properties) : Block(settings), HexBreakBlockAware {
    override fun onHexcastingBreak(env: CastingEnvironment, pos: BlockPos, state: BlockState) {
        val player = env.castingEntity as? ServerPlayer ?: return
        if (!player.isCreative) escape(env.world, player)
    }

    companion object {
        fun protect(event: BreakBlockEvent) {
            val world = event.level as? ServerLevel ?: return
            val player = event.player as? ServerPlayer ?: return
            if (event.state.block !is SkyboxBlock || player.isCreative) return
            event.isCanceled = true
            escape(world, player)
        }

        private fun escape(world: ServerLevel, player: ServerPlayer) {
            OpBanish.banish(world, player)
            player.health = maxOf(1f, player.health - 4)
            player.needsSync = true
            player.addEffect(MobEffectInstance(MobEffects.NAUSEA, 600, 3, false, true))
        }
    }
}
