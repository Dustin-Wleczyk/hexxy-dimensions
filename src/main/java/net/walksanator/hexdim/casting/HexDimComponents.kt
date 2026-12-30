package net.walksanator.hexdim.casting

import at.petrak.hexcasting.api.casting.eval.CastingEnvironmentComponent
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.Vec3
import net.walksanator.hexdim.util.Room

class HexDimComponents {
    class VecInRange(val oldWorld: ServerLevel, val room: Room) : CastingEnvironmentComponent.IsVecInRange {
        class Key : CastingEnvironmentComponent.Key<VecInRange>
        companion object {val KEY = Key()}
        override fun getKey(): CastingEnvironmentComponent.Key<*> = KEY

        override fun onIsVecInRange(p0: Vec3, p1: Boolean): Boolean = withinRoom(room,p0)
    }
    class HasPermissionsAt(val room: Room) : CastingEnvironmentComponent.HasEditPermissionsAt {
        class Key : CastingEnvironmentComponent.Key<HasPermissionsAt>
        companion object {val KEY = Key()}
        override fun getKey(): CastingEnvironmentComponent.Key<*> = KEY

        override fun onHasEditPermissionsAt(p0: BlockPos, p1: Boolean): Boolean = withinRoom(room,Vec3(
            p0.x.toDouble(),
            p0.y.toDouble(),
            p0.z.toDouble()
        ))
    }
    companion object {
        fun withinRoom(room: Room, pos: Vec3): Boolean {
            val withinX = room.getX() <= pos.x && pos.x <= room.getX() + room.getW()
            val withinY = pos.y >= 0.0 && pos.y < room.height
            val withinZ = room.getY() <= pos.z && pos.z <= room.getY() + room.getH()
            return withinX && withinY && withinZ
        }
    }
}
