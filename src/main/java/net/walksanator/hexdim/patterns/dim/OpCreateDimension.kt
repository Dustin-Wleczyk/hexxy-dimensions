package net.walksanator.hexdim.patterns.dim

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import net.minecraft.server.level.ServerPlayer
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.walksanator.hexdim.HexxyDimensions
import net.walksanator.hexdim.casting.VarMediaOutputAction
import net.walksanator.hexdim.iotas.PermissionStrings
import net.walksanator.hexdim.iotas.RoomIota

class OpCreateDimension : VarMediaOutputAction {
    override val argc: Int = 3

    override fun execute(args: List<Iota>, env: CastingEnvironment): VarMediaOutputAction.CastResult {
        if (args[0] is DoubleIota) {
            if (args[1] is DoubleIota) {
                if (args[2] is DoubleIota) {
                    val cfg = HexxyDimensions.CONFIG
                    val x = (args[0] as DoubleIota).double.toInt().coerceIn(1,cfg.x_limit)
                    val y = (args[1] as DoubleIota).double.toInt().coerceIn(1,cfg.y_limit)
                    val z = (args[2] as DoubleIota).double.toInt().coerceIn(1,cfg.z_limit)
                    val cost = x*y*z*MediaConstants.QUENCHED_SHARD_UNIT/2
                    HexxyDimensions.logger.info("Allocating room %s %s %s by user".format(x,y,z, (env.castingEntity as? ServerPlayer)?.name))
                    return Spell(x,y,z,cost,listOf(), (env.castingEntity as? ServerPlayer))
                }
                throw MishapInvalidIota(args[2],2, Component.literal("Excepted a double"))
            }
            throw MishapInvalidIota(args[1],1, Component.literal("Excepted a double"))
        }
        throw MishapInvalidIota(args[0],0, Component.literal("Excepted a double"))
    }

    class Spell(val x: Int, val y: Int, val z: Int, c: Long,p: List<ParticleSpray>, val caster: ServerPlayer?) : VarMediaOutputAction.CastResult(c,p) {
        override fun run(env: CastingEnvironment): List<Iota> {
            val storage = HexxyDimensions.STORAGE.get()
            val room = storage.mallocRoom(Pair(x, z), y)
            val cfg = HexxyDimensions.CONFIG
            if (x == cfg.x_limit && y == cfg.y_limit && z == cfg.z_limit && caster != null) {
                val resloc = Identifier.fromNamespaceAndPath("hexdim","how")
                val adv = caster.level().server.advancements.get(resloc)
                if(adv!=null)caster.advancements.award(adv,"requirement")
            }
            if (room != null) {
                val perms = List(PermissionStrings.field.size) { true }
                return listOf(RoomIota(
                    Pair(storage.all.size-1,room.key!!),
                    null,
                    perms)
                )
            }

            return listOf() //TODO: make a mishap for failing to allocate room...
        }

    }
}
