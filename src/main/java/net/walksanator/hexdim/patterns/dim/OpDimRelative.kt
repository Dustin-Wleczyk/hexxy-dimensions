package net.walksanator.hexdim.patterns.dim

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.network.chat.Component
import net.minecraft.world.phys.Vec3
import net.walksanator.hexdim.HexxyDimensions
import net.walksanator.hexdim.iotas.RoomIota

class OpDimRelative(private val convertTo: Boolean) : ConstMediaAction {
    override val argc = 2
    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val input = args[1]
        if (input.type != Vec3Iota.TYPE) {throw MishapInvalidIota(input,1, Component.translatable("hexcasting.iota.hexcasting:vec3"))}
        val room = args[0]
        if (room.type != RoomIota.TYPE) {throw MishapInvalidIota(room,0, Component.translatable("hexdim.iota.room"))}
        val payload = (room as RoomIota).pay
        val roomInstance = HexxyDimensions.STORAGE.get().all[payload.first]
        roomInstance.keyCheckNoCarveCheck(payload.second) // this mishaps if room was deleted
        val v3 = (input as Vec3Iota).vec3
        return listOf(Vec3Iota(if (convertTo) {
            Vec3(
                v3.x - roomInstance.getX(),
                v3.y,
                v3.z - roomInstance.getY()
            )
        } else {
            Vec3(
                roomInstance.getX() + v3.x,
                v3.y,
                roomInstance.getY() + v3.z
            )
        }))
    }
}
