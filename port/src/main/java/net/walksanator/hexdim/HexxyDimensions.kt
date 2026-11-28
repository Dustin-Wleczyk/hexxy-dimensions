package net.walksanator.hexdim
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.core.BlockPos
import net.walksanator.hexdim.util.Rectangle
import java.util.Optional
@net.neoforged.fml.common.Mod("hexdim")
class HexdimNative(bus:net.neoforged.bus.api.IEventBus){init{HexxyDimensions.init(bus)}}
object HexxyDimensions {
 const val MOD_ID="hexdim"
 val logger=org.slf4j.LoggerFactory.getLogger(MOD_ID)
 var STORAGE:Optional<HexxyDimStorage> = Optional.empty()
 var CONFIG=HexxyDimConfig()
 fun init(bus:net.neoforged.bus.api.IEventBus){
 net.walksanator.hexdim.iotas.IotaTypes.registerTypes(bus)
 net.walksanator.hexdim.patterns.DimPatternRegistry.registerPatterns(bus)
 net.walksanator.hexdim.blocks.BlockRegistry.register(bus)
 net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,
     net.walksanator.hexdim.blocks.SkyboxBlock::protect)
 net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener {e:net.neoforged.neoforge.event.server.ServerStartedEvent->
 val config=net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("hexdim.json")
 if(java.nio.file.Files.exists(config))try{java.nio.file.Files.newBufferedReader(config).use{CONFIG=com.google.gson.GsonBuilder().setLenient().create().fromJson(it,HexxyDimConfig::class.java)}}catch(ex:com.google.gson.JsonParseException){logger.error("Failed to load config, resetting defaults",ex);CONFIG=HexxyDimConfig()}
 STORAGE=Optional.of(HexxyDimStorage.getServerState(e.server))
 }
 net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener {e:net.neoforged.neoforge.event.tick.ServerTickEvent.Post->if(STORAGE.isPresent)STORAGE.get().carveRoomTick()}
 net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener {e:net.neoforged.neoforge.event.server.ServerStoppingEvent->if(STORAGE.isPresent)STORAGE.get().setDirty();val path=net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("hexdim.json");java.nio.file.Files.writeString(path,com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(CONFIG));STORAGE=Optional.empty()}
 net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener {e:net.neoforged.neoforge.event.RegisterCommandsEvent->HexdimCommands.register(e.dispatcher)}
 }
 fun breakpoint_target(){logger.debug("HIT THE BREAKPOINT")}
}
fun fillAreaWithBlock(world: Level, start: Pair<Int, Int>, end: Pair<Int, Int>, y: Int, block: Block) {
    for (x in start.first until end.first) {
        for (z in start.second until end.second) {
            world.setBlock(BlockPos(x, y, z), block.defaultBlockState(), 3) // Use 3 for block update
        }
    }
}

fun outlineRectangle(world: Level, rectangle: Rectangle, yLevel: Int, block: Block) {
    for (x in rectangle.x until rectangle.x + rectangle.w) {
        world.setBlock(BlockPos(x, yLevel, rectangle.y), block.defaultBlockState(), 3)
        world.setBlock(BlockPos(x, yLevel, rectangle.y + rectangle.h - 1), block.defaultBlockState(), 3)
    }

    for (z in rectangle.y until rectangle.y + rectangle.h) {
        world.setBlock(BlockPos(rectangle.x, yLevel, z), block.defaultBlockState(), 3)
        world.setBlock(BlockPos(rectangle.x + rectangle.w - 1, yLevel, z), block.defaultBlockState(), 3)
    }
}

fun findRectangle(pointX: Int, pointY: Int, rectangles: List<Rectangle>): Rectangle {
    for (rectangle in rectangles) {
        if (pointX in rectangle.x until (rectangle.x + rectangle.w) &&
            pointY in rectangle.y until (rectangle.y + rectangle.h)
        ) {
            return rectangle
        }
    }
    return rectangles[0]
}
