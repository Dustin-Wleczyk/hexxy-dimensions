package net.walksanator.hexdim.iotas

import at.petrak.hexcasting.api.casting.iota.Iota
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.Tag
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.Vec3
import net.walksanator.hexdim.HexxyDimensions
import net.walksanator.hexdim.util.Room

open class RoomIota(val pay: Pair<Int,Int>,val spawnpos: Vec3?,var permissions: List<Boolean>) : Iota({TYPE}) {

    init {
        val pc = permissions.toMutableList()
        while (pc.size < PermissionStrings.field.size) {
            pc.add(PermissionStrings.defaults[pc.size])//copy defaults
        }
        permissions = pc
    }

    constructor(pay: Pair<Int, Int>): this(pay,null,PermissionStrings.defaults)
    constructor(pay: Pair<Int, Int>, spawnpos: Vec3?): this(pay,spawnpos, PermissionStrings.defaults)

    override fun isTruthy(env:at.petrak.hexcasting.api.casting.eval.CastingEnvironment?): Boolean = true

    fun getRoomIndex(): Pair<Int, Int> = pay
    fun getRoomValue(): Room {
        val storage = HexxyDimensions.STORAGE.get()
        val room = storage.all[pay.first]
        room.keyCheck(pay.second)
        return room
    }

    fun getTeleportPosition(): Vec3 {
        val room = getRoomValue()
        return if (spawnpos != null) {
            Vec3(
                room.getX().toDouble(),
                room.height.toDouble(),
                room.getY().toDouble()
            ).add(spawnpos)
        } else {
            Vec3(
                (room.getX().toDouble() + (room.getW().toDouble()/2)),
                0.0,
                (room.getY().toDouble() + (room.getH().toDouble()/2))
            )
        }
    }

    override fun toleratesOther(p0: Iota): Boolean {
        if (p0 != null) {
            return if (p0.type == TYPE) {
                (p0 as RoomIota).pay == pay
            } else {
                false
            }
        }
        return false
    }

    fun serialize(): CompoundTag {
        val nbt = CompoundTag()
        nbt.putInt("idx",pay.first)
        nbt.putInt("key",pay.second)
        nbt.putBoolean("doOffset",spawnpos != null)
        if (spawnpos != null) {
            nbt.putDouble("ox",spawnpos.x)
            nbt.putDouble("oy",spawnpos.y)
            nbt.putDouble("oz",spawnpos.z)
        }
        nbt.putByteArray("permissions",permissions.map { (if (it) {1} else {0}).toByte() }.toByteArray())
        return nbt
    }

    override fun hashCode()=pay.hashCode()
    override fun display():net.minecraft.network.chat.Component = net.minecraft.network.chat.Component.literal("Room ${spawnpos ?: ""} [${permissions.toPermissionString()}] ${pay.second.toString(16)}").withColor(TYPE.color())
    fun copy(pay: Pair<Int,Int> = this.pay, spawnpos: Vec3? = this.spawnpos, permissions: List<Boolean> = this.permissions) = RoomIota(pay,spawnpos,permissions)

    companion object {
        val TYPE = RoomIotaType()
    }
}
