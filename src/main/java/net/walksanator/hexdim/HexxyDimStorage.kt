package net.walksanator.hexdim

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.common.lib.HexItems
import at.petrak.hexcasting.common.lib.HexParticles
import at.petrak.hexcasting.common.particles.ConjureParticleOptions
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtAccounter
import net.minecraft.nbt.NbtIo
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.resources.ResourceKey
import net.minecraft.core.registries.Registries
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.DyeColor
import net.minecraft.resources.Identifier
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.Vec3
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.storage.LevelResource
import net.minecraft.world.level.chunk.status.ChunkStatus
import net.walksanator.hexdim.util.Rectangle
import net.walksanator.hexdim.util.Room
import net.walksanator.hexdim.util.addRectangle
import java.nio.file.Files
import java.util.*
import kotlin.collections.ArrayList

fun IntArray.chunked(size: Int): List<IntArray> {
    val result = mutableListOf<IntArray>()
    var index = 0

    while (index < this.size) {
        val chunk = this.copyOfRange(index, minOf(index + size, this.size))
        result.add(chunk)
        index += size
    }

    return result
}

class HexxyDimStorage : SavedData() {
    val open = ArrayList<Room>()
    val all = ArrayList<Room>()
    val free = ArrayList<Int>()
    var world: ServerLevel? = null

    val beamDebugPlayers: MutableList<ServerPlayer> = mutableListOf()

    val uncarvedRooms: MutableList<Pair<Room,Iterator<BlockPos>>> = mutableListOf()

    fun enqueRoomCarving(room: Room) {
        if (!uncarvedRooms.map {it.first}.contains(room)) {
            uncarvedRooms.add(Pair(room,room.stream()))
        }
    }

    fun enqueRoomCarvings(rooms: Collection<Room>) {
        rooms.forEach { enqueRoomCarving(it) }
    }

    fun writeNbt(nbt: CompoundTag): CompoundTag {
        val rectangles = IntArray(all.size * Room.argc)
        for ((idx, rect) in all.withIndex()) {
            rect.toIntArray().copyInto(rectangles, idx * Room.argc)
        }
        nbt.putIntArray("rects", rectangles)
        nbt.putIntArray("free", free.toIntArray())
        return nbt
    }

    fun mallocRoom(size: Pair<Int, Int>, height: Int): Room? {
        val size2 = Pair(size.first + X_PADDING, size.second + Y_PADDING)
        val posRect = addRectangle(size2, height, this, Pair(0, 0), Pair(X_PADDING, Y_PADDING))
        setDirty()
        return if (posRect) {
            all.last()
        } else {
            null
        }
    }

     fun carveRoomTick() {
         val zero = 0.toDouble()
         val blocksPerTick = HexxyDimensions.CONFIG.BlocksPerTick
         for (carver in uncarvedRooms) {
             //HexxyDimensions.logger.info("carve one block from %s".format(room))
             val iter = carver.second
             val room = carver.first
             for (`_` in 1..blocksPerTick) {
                 if (!iter.hasNext()) {
                     room.isDone = true
                     break
                 }
                 val pos = iter.next()

                 val chunkPos = world?.getChunk(pos)!!.pos
                 val chunk = world?.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.FULL, true)

                 world?.setBlock(pos,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL)
                 ParticleSpray.burst(
                     Vec3(
                         pos.x.toDouble()+0.5,
                        pos.y.toDouble()+0.5,
                        pos.z.toDouble()+0.5,
                        ), 1.0, 10
                 ).sprayParticles(world!!, FrozenPigment(HexItems.DYE_PIGMENTS[DyeColor.LIGHT_BLUE]!!.get().defaultInstance, UUID.randomUUID()))

                 for (player in beamDebugPlayers) {
                     player.teleportTo(pos.x.toDouble()+0.5,pos.y.toDouble()+0.5,pos.z.toDouble()+0.5)
                 }

                 //world?.randomAlivePlayer?.teleport(pos.x.toDouble()+0.5,pos.y.toDouble()+0.5,pos.z.toDouble()+0.5)

                 room.blocksCarved+=1
                 this.setDirty()
             }
         }
         uncarvedRooms.removeIf {
             val done = it.first.isDone
             if (done) {
                 HexxyDimensions.logger.info("Finished Carving room %s".format(all.indexOf(it.first)))
             }
             return@removeIf done
         }
     }

    fun insertRoom(room: Room) {
        all.add(room)
        open.add(room)
        if (!room.isDone) {
            enqueRoomCarving(room)
        }
    }

    fun closeRoomsBulk(rect: List<Rectangle>) {
        val toClose: MutableList<Room> = mutableListOf()
        for (x in open) {
            for (y in rect) {
                if (x.rect == y) toClose.add(x)
            }
        }
        for (room in toClose) {
            open.remove(room)
        }
    }

    fun freeRoom(index: Int) {
        free.add(index)
        all[index].isDone = false
        all[index].blocksCarved = 0
        enqueRoomCarving(all[index]) // we have got to clear this room
    }

    companion object {
        const val X_PADDING = 64
        const val Y_PADDING = 64
        fun createFromNBT(nbt: CompoundTag): HexxyDimStorage {
            val storage = HexxyDimStorage()
            val rectangles = nbt.getIntArray("rects").orElseGet{IntArray(0)}
            for (i in rectangles.chunked(Room.argc)) {
                storage.insertRoom(Room(i))
            }

            nbt.getIntArray("free").orElseGet{IntArray(0)}.toCollection(storage.free)

            storage.enqueRoomCarvings(
                storage.all.filter { room -> !room.isDone }
            )

            return storage
        }

        val CODEC:com.mojang.serialization.Codec<HexxyDimStorage> = CompoundTag.CODEC.xmap(::createFromNBT) { it.writeNbt(CompoundTag()) }
        val TYPE=net.minecraft.world.level.saveddata.SavedDataType<HexxyDimStorage>(Identifier.fromNamespaceAndPath("hexdim","hexdim"),java.util.function.Supplier{HexxyDimStorage()},CODEC)
        val DIMENSION=ResourceKey.create(Registries.DIMENSION,Identifier.fromNamespaceAndPath("hexdim","hexdim"))
        fun getServerState(server: MinecraftServer): HexxyDimStorage {
            val world = requireNotNull(server.getLevel(DIMENSION)) { "Missing registered hexdim:hexdim dimension" }
            val storage = world.dataStorage
            val state = storage.get(TYPE) ?: importHistoricalState(server)?.also { storage.set(TYPE, it) }
                ?: storage.computeIfAbsent(TYPE)
            state.world = world
            state.setDirty()
            return state
        }

        private fun importHistoricalState(server: MinecraftServer): HexxyDimStorage? {
            val directory = server.getWorldPath(LevelResource.ROOT).resolve("dimensions/hexdim/hexdim/data")
            val original = directory.resolve("hexdim.dat")
            if (Files.exists(directory.resolve("hexdim/hexdim.dat")) || Files.notExists(original)) return null
            val wrapper = NbtIo.readCompressed(original, NbtAccounter.create(64L * 1024 * 1024))
            val data = wrapper.getCompound("data").orElseThrow { IllegalArgumentException("Missing room data in $original") }
            val rooms = data.getIntArray("rects").orElseThrow { IllegalArgumentException("Missing room array in $original") }
            val free = data.getIntArray("free").orElseThrow { IllegalArgumentException("Missing free room array in $original") }
            require(rooms.size % Room.argc == 0 && free.all { it in 0 until rooms.size / Room.argc }) {
                "Malformed historical room or free array in $original"
            }
            return createFromNBT(data)
        }
    }
}
