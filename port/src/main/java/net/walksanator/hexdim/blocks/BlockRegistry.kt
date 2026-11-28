package net.walksanator.hexdim.blocks
object BlockRegistry {
 val BLOCKS=net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK,"hexdim")
 val ITEMS=net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.ITEM,"hexdim")
 val SKYBOX=BLOCKS.register("skybox",java.util.function.Supplier { SkyboxBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,net.minecraft.resources.Identifier.parse("hexdim:skybox"))).noLootTable().lightLevel{15}.mapColor(net.minecraft.world.level.material.MapColor.TERRACOTTA_PURPLE).strength(5f,3600000f).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE)) })
 val SKYBOX_ITEM=ITEMS.register("skybox",java.util.function.Supplier { net.minecraft.world.item.BlockItem(SKYBOX.get(),net.minecraft.world.item.Item.Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM,net.minecraft.resources.Identifier.parse("hexdim:skybox")))) })
 fun register(bus:net.neoforged.bus.api.IEventBus){BLOCKS.register(bus);ITEMS.register(bus)}
}
