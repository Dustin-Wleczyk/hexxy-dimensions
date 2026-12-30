package net.walksanator.hexdim.patterns.dim

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.mishaps.MishapDisallowedSpell
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.world.entity.Entity
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.level.ServerLevel
import net.minecraft.network.chat.Component
import net.minecraft.world.phys.Vec3
import net.minecraft.world.level.Level
import net.walksanator.hexdim.casting.HexDimComponents
import net.walksanator.hexdim.mishap.MishapInvalidEnv

class OpBanish : ConstMediaAction {
    override val argc = 1
    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val ext = env.getExtension(HexDimComponents.VecInRange.KEY)
        val envEnabled = ext != null
        if (envEnabled) {
            val iota = args[0]
            val world = env.world.server.getLevel(Level.OVERWORLD)!!
            when (iota.type) {
                ListIota.TYPE -> {
                    val iotas = (iota as ListIota).list.filter { value -> value.type == EntityIota.TYPE }
                    if (iotas.isEmpty()) {
                        throw MishapInvalidIota(iota, 0, Component.literal("List contains no entities"))
                    }
                    for (entity in iotas) {
                        val target = (entity as EntityIota).getEntity(env.world)!!
                        env.assertEntityInRange(target)
                        banish(world, target)
                    }
                }
                EntityIota.TYPE -> {
                    val target = (iota as EntityIota).getEntity(env.world)!!
                    env.assertEntityInRange(target)
                    banish(world, target)
                }
                else -> throw MishapInvalidIota(iota,0,Component.literal("Iota is not a list of entities or entity"))
            }
        } else {
            throw MishapInvalidEnv()
        }
        return listOf()
    }

    companion object {
        fun banish(world:ServerLevel,target:Entity){val server=world.server
            val data=if(target is ServerPlayer)target.respawnConfig?.respawnData()else null
            val destination=if(data!=null)server.getLevel(data.dimension())?:server.overworld()else server.overworld()
            val pos=Vec3.atCenterOf(data?.pos()?:destination.respawnData.pos())
            target.teleport(net.minecraft.world.level.portal.TeleportTransition(destination,pos,Vec3.ZERO,data?.yaw()?:0f,0f,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING))
        }
    }
}
