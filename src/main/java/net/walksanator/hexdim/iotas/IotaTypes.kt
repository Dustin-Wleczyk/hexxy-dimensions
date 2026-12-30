package net.walksanator.hexdim.iotas
object IotaTypes {
 val TYPES=net.neoforged.neoforge.registries.DeferredRegister.create(at.petrak.hexcasting.api.HexRegistries.IOTA_TYPE,"hexdim")
 val LEGACY_ENTRY_IOTA_TYPE=LegacyEntryIotaType()
 val ROOM=TYPES.register("room",java.util.function.Supplier{RoomIota.TYPE})
 val ENTRY=TYPES.register("entry",java.util.function.Supplier{LEGACY_ENTRY_IOTA_TYPE})
 fun registerTypes(bus:net.neoforged.bus.api.IEventBus)=TYPES.register(bus)
}
