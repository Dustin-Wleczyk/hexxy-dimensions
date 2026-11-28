package net.walksanator.hexdim

import at.petrak.hexcasting.api.item.IotaHolderItem
import at.petrak.hexcasting.common.items.magic.ItemMediaBattery
import com.google.gson.GsonBuilder
import com.google.gson.JsonParseException
import com.mojang.brigadier.arguments.IntegerArgumentType.getInteger
import com.mojang.brigadier.arguments.IntegerArgumentType.integer
import net.minecraft.world.level.block.Block
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BlockItem
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.Registry
import net.minecraft.server.level.ServerPlayer
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.Vec3
import net.minecraft.world.level.Level
import net.walksanator.hexdim.blocks.BlockRegistry
import net.walksanator.hexdim.iotas.IotaTypes
import net.walksanator.hexdim.iotas.RoomIota
import net.walksanator.hexdim.patterns.DimPatternRegistry
import net.walksanator.hexdim.util.Rectangle
import org.slf4j.LoggerFactory
import java.nio.file.StandardOpenOption
import java.util.*
import kotlin.io.path.exists
import kotlin.io.path.reader
import kotlin.io.path.writeText
import kotlin.random.Random

import net.minecraft.commands.Commands.literal
import net.minecraft.commands.Commands.argument
import net.walksanator.hexdim.HexxyDimensions.STORAGE
object HexdimCommands {fun register(dispatch:com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack>){
                dispatch.register(literal("hexdim")
                    .then(literal("allocate")
                        .requires { src -> src.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_OWNER) }
                        .then(literal("random")
                            .executes {
                                val w = kotlin.random.Random.nextInt(32,64)
                                val h = kotlin.random.Random.nextInt(32,64)
                                val storage = STORAGE.get()
                                try {
                                    val placed = storage.mallocRoom(Pair(w, h), 10)
                                    if (placed == null) {
                                        it.source.sendFailure(
                                            Component.literal(
                                                "failed to place rectangle (%s,%s)".format(
                                                    w,
                                                    h
                                                )
                                            )
                                        )
                                    } else {
                                        it.source.sendSystemMessage(
                                            Component.literal(
                                                "placed rectangle (%s,%s)".format(
                                                    w,
                                                    h
                                                )
                                            )
                                        )
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }

                                1
                            }
                        )
                        .then(argument("x", integer(0))
                            .then(argument("y", integer(0))
                                .then(argument("z", integer(0))
                                    .executes {
                                        val w = getInteger(it, "x")
                                        val h = getInteger(it, "z")
                                        val height = getInteger(it, "y")
                                        val storage = STORAGE.get()
                                        storage.mallocRoom(Pair(w, h), height)
                                            ?: throw com.mojang.brigadier.exceptions.SimpleCommandExceptionType(
                                                Component.literal(
                                                    "failed to place rectangle (%s,%s)".format(
                                                        w,
                                                        h
                                                    )
                                                )
                                            ).create()

                                        1
                                    }
                                )

                            )
                        )
                    )
                    .then(literal("query")
                        .then(literal("carveQueue")
                            .executes {
                                val storage = STORAGE.get()
                                val uncarved = storage.uncarvedRooms
                                val rooms = storage.all

                                it.source.sendSystemMessage(
                                    Component.literal(
                                        "Rooms that need carving: %s\nin the queue %s".format(
                                            storage.all.filter { room -> !room.isDone }
                                                .map { room -> storage.all.indexOf(room) }.toString(),
                                            uncarved.map { rooms.indexOf(it.first) }
                                        )
                                    )
                                )
                                1
                            }
                        )
                        .then(argument("index", integer(0))
                            .executes {
                                val idx = getInteger(it, "index")
                                val storage = STORAGE.get()
                                if (idx >= storage.all.size) {
                                    it.source.sendFailure(
                                        Component.literal(
                                            "index is out of bounds range 0..%s".format(
                                                storage.all.size
                                            )
                                        )
                                    )
                                } else {
                                    val room = storage.all[idx]
                                    val rect = room.rect
                                    it.source.sendSystemMessage(Component.literal("Information for room: %s".format(idx)))
                                    it.source.sendSystemMessage(
                                        Component.literal(
                                            "Perimeter: (xywh) %s, %s, %s, %s".format(
                                                rect.x,
                                                rect.y,
                                                rect.w,
                                                rect.h
                                            )
                                        )
                                    )
                                    it.source.sendSystemMessage(
                                        Component.literal(
                                            "Room Size: (xyz) %s, %s, %s,".format(
                                                room.getW(),
                                                room.height,
                                                room.getH()
                                            )
                                        )
                                    )
                                    it.source.sendSystemMessage(Component.literal("Carved?: %s".format(room.isDone)))
                                    it.source.sendSystemMessage(Component.literal("Carved: %s blocks".format(room.blocksCarved)))
                                }

                                1
                            }
                        )
                        .executes {
                            val storage = STORAGE.get()
                            it.source.sendSystemMessage(
                                Component.literal(
                                    "Room Stats,\n allocated: %s\n open: %s\n free: %s\n toCarve: %s".format(
                                        storage.all.size, storage.open.size, storage.free.size,
                                        storage.all.filter { room -> !room.isDone }.size
                                    )
                                )
                            )
                            1
                        }
                    )
                    .then(literal("warp")
                        .requires { src -> src.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_OWNER) }
                        .then(argument("index", integer(0))
                            .executes {
                                val idx = getInteger(it, "index")
                                val storage = STORAGE.get()
                                if (idx >= storage.all.size) {
                                    it.source.sendFailure(
                                        Component.literal(
                                            "index is out of bounds range 0..%s".format(
                                                storage.all.size
                                            )
                                        )
                                    )
                                } else {
                                    val room = storage.all[idx]
                                    val ent = it.source.entity!!
                                    ent.teleport(net.minecraft.world.level.portal.TeleportTransition(storage.world!!,Vec3(room.getX()+0.5,0.0,room.getY()+0.5),Vec3.ZERO,0f,0f,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING))
                                }
                                1
                            }
                        )
                    )
                    .then(literal("dump")
                        .requires { src -> src.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_OWNER) }
                        .then(argument("idx", integer(0))
                            .executes {
                                val idx = getInteger(it, "idx")
                                val storage = STORAGE.get()
                                if (idx >= storage.all.size) {
                                    it.source.sendFailure(
                                        Component.literal(
                                            "index is out of bounds range 0..%s".format(
                                                storage.all.size
                                            )
                                        )
                                    )
                                } else {
                                    val plr = (it.source.entity!! as Player)
                                    val hand = plr.mainHandItem
                                    if (hand.item is IotaHolderItem) {
                                        (hand.item as IotaHolderItem).writeDatum(
                                            hand,
                                            RoomIota(Pair(idx, storage.all[idx].key!!))
                                        )
                                    } else {
                                        val ohand = plr.offhandItem
                                        if (ohand.item is IotaHolderItem) {
                                            (ohand.item as IotaHolderItem).writeDatum(
                                                ohand,
                                                RoomIota(Pair(idx, storage.all[idx].key!!))
                                            )
                                        }
                                    }
                                }
                                1
                            }
                        )
                    )
                    .then(literal("queue")
                        .requires { src -> src.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_OWNER) }
                        .then(argument("index", integer(0))
                            .executes {
                                try {
                                    val idx = getInteger(it, "index")
                                    val storage = STORAGE.get()
                                    if (idx >= storage.all.size) {
                                        it.source.sendFailure(
                                            Component.literal(
                                                "index is out of bounds range 0..%s".format(
                                                    storage.all.size
                                                )
                                            )
                                        )
                                    } else {
                                        val room = storage.all[idx]
                                        room.isDone = false
                                        room.blocksCarved = 0
                                        storage.enqueRoomCarving(room)
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                                1
                            }
                        )
                    )
                    .then(literal("debug")
                        .then(literal("beam")
                            .executes {
                                val storage = STORAGE.get()
                                val ent = it.source.entity
                                if (ent is ServerPlayer) {
                                    if (!storage.beamDebugPlayers.contains(ent)) {
                                        storage.beamDebugPlayers.add(ent)
                                    } else {storage.beamDebugPlayers.remove(ent)}
                                }
                                1
                            }
                        )
                        .then(literal("phial")
                            .executes {
                                val player = (it.source.entity as ServerPlayer)
                                val item = player.useItem
                                if (item.item is ItemMediaBattery) {
                                    item.set(at.petrak.hexcasting.common.lib.HexDataComponents.MEDIA_MAX.get(),Long.MAX_VALUE)
                                    item.set(at.petrak.hexcasting.common.lib.HexDataComponents.MEDIA.get(),Long.MAX_VALUE)
                                }
                                1
                            }
                        )
                    )
                )
}}
