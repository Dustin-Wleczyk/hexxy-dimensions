package org.hexcasting.addons.acceptance;
import at.petrak.hexcasting.api.HexRegistries;
import at.petrak.hexcasting.api.casting.*;
import at.petrak.hexcasting.api.casting.arithmetic.Arithmetic;
import at.petrak.hexcasting.api.casting.eval.*;
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv;
import at.petrak.hexcasting.api.casting.eval.vm.*;
import at.petrak.hexcasting.api.casting.iota.*;
import at.petrak.hexcasting.api.casting.math.*;
import at.petrak.hexcasting.api.utils.TreeList;
import at.petrak.hexcasting.common.lib.hex.HexActions;
import at.petrak.hexcasting.common.msgs.MsgNewSpellPatternS2C;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.common.lib.HexItems;
import at.petrak.hexcasting.api.misc.MediaConstants;



import io.netty.buffer.Unpooled;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import java.nio.file.*;
import java.util.*;

@Mod("hexdim_acceptance")
public final class HexdimAcceptance {
 private int loadedProgress=-1;
 public HexdimAcceptance(){NeoForge.EVENT_BUS.addListener((ServerStartedEvent e)->{e.getServer().overworld().setChunkForced(0,0,true);var storage=net.walksanator.hexdim.HexxyDimensions.INSTANCE.getSTORAGE().get();if(!storage.getAll().isEmpty())loadedProgress=storage.getAll().getFirst().getBlocksCarved();});NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e)->{if(e.getServer().getTickCount()==10)started(new ServerStartedEvent(e.getServer()));});}

 static void check(boolean b,String m){if(!b)throw new IllegalStateException(m);}
 @SuppressWarnings("unchecked") static Registry<ActionRegistryEntry> actions(){return (Registry<ActionRegistryEntry>)BuiltInRegistries.REGISTRY.getValue(HexRegistries.ACTION.identifier());}
 static HexPattern pattern(String id){var e=actions().getValue(Identifier.fromNamespaceAndPath("hexdim",id));check(e!=null,"registered "+id);return e.prototype();}
 static CastingImage image(List<Iota> stack){return new CastingImage(TreeList.from(stack),0,TreeList.empty(),false,false,0,Map.of());}
 static CastingVM run(ServerPlayer p,CastingImage image,List<Iota> program,boolean success){var vm=new CastingVM(image,new StaffCastEnv(p,InteractionHand.MAIN_HAND));var result=vm.queueExecuteAndWrapIotas(program,p.level());check(result.getResolutionType().getSuccess()==success,"VM resolution "+result.getResolutionType()+" program="+program);return vm;}
 static CastingVM cast(ServerPlayer p,List<Iota> stack,HexPattern pattern,boolean success){return run(p,image(stack),List.of(new PatternIota(pattern)),success);}
 static Iota top(CastingVM vm){return vm.getImage().getStack().getLast();}
 static ListIota list(double... values){return new ListIota(Arrays.stream(values).mapToObj(v->(Iota)new DoubleIota(v)).toList());}
 static void numbers(Iota actual,double... expected){check(actual instanceof ListIota,"list result");var a=((ListIota)actual).getList();check(a.size()==expected.length,"list size "+a);for(int i=0;i<expected.length;i++)check(a.get(i).equals(new DoubleIota(expected[i])),"ordered list element "+i);}

 static ItemStack item(String id){return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("hexdim",id)));}
 static Vec3Iota pos(int x,int y,int z){return new Vec3Iota(new Vec3(x,y,z));}
 static PatternIota action(net.minecraft.core.Holder<ActionRegistryEntry> h){return new PatternIota(h.value().prototype());}
 static void fund(ServerPlayer p){p.getInventory().clearContent();p.getInventory().setItem(9,new ItemStack(HexItems.CHARGED_AMETHYST.get(),64));}
 static void bullet(ItemStack stack,List<Iota> code){check(HexAPI.instance().findIotaHolder(stack).writeIota(new ListIota(code),false),"native bullet write through base API");}
 static HexPattern great(ServerLevel l,String id){var key=ResourceKey.create(HexRegistries.ACTION,Identifier.fromNamespaceAndPath("hexdim",id));var pair=at.petrak.hexcasting.server.ScrungledPatternsSave.open(l).lookupReverse(key);check(pair!=null,"original per-world expose-mind tag");return new HexPattern(pair.getSecond().canonicalStartDir(),pair.getFirst());}
 static void saveItem(Path dir,String name,ItemStack stack,ServerLevel l)throws Exception {NbtIo.writeCompressed((CompoundTag)ItemStack.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE,l.registryAccess()),stack).getOrThrow(),dir.resolve(name));}
 static ItemStack loadItem(Path dir,String name,ServerLevel l)throws Exception {return ItemStack.CODEC.parse(RegistryOps.create(NbtOps.INSTANCE,l.registryAccess()),NbtIo.readCompressed(dir.resolve(name),NbtAccounter.unlimitedHeap())).getOrThrow();}


 void first(ServerPlayer p,ServerLevel l,Path dir)throws Exception {fund(p);var adv=l.getServer().getAdvancements().get(Identifier.parse("hexcasting:enlightenment"));for(var c:adv.value().criteria().keySet())p.getAdvancements().award(adv,c);var storage=net.walksanator.hexdim.HexxyDimensions.INSTANCE.getSTORAGE().get();check(storage.getWorld()!=null&&storage.getWorld().dimension().identifier().toString().equals("hexdim:hexdim"),"native data-driven dimension loads");
 var roomIota=(net.walksanator.hexdim.iotas.RoomIota)top(cast(p,List.of(new DoubleIota(2),new DoubleIota(2),new DoubleIota(2)),great(l,"dim/create"),true));check(storage.getAll().size()==1&&p.getInventory().getItem(9).getCount()==52,"real registered allocation and original120dust cost");var room=storage.getAll().get(roomIota.getPay().getFirst());check(!room.isDone(),"new room queued uncarved");check(!((BooleanIota)top(cast(p,List.of(roomIota),pattern("dim/carved"),true))).getBool(),"registered carve status false");check(top(cast(p,List.of(roomIota),pattern("dim/time"),true)).equals(new DoubleIota(8)),"registered remaining volume");for(int i=0;i<3;i++)storage.carveRoomTick();check(room.getBlocksCarved()==3&&!room.isDone(),"actual partial native carving");
 var focus=new ItemStack(HexItems.FOCUS.get());check(HexAPI.instance().findIotaHolder(focus).writeIota(roomIota,false),"native focus accepts room iota");saveItem(dir,"room-focus.dat",focus,l);var wire=new RegistryFriendlyByteBuf(Unpooled.buffer(),l.registryAccess());try{ItemStack.STREAM_CODEC.encode(wire,focus);var decoded=ItemStack.STREAM_CODEC.decode(wire);check(HexAPI.instance().findIotaHolder(decoded).readIota().equals(roomIota)&&wire.readableBytes()==0,"nested room iota native wire");}finally{wire.release();}Files.writeString(dir.resolve("room-key.txt"),room.getKey().toString());

 }
 void restart(ServerPlayer p,ServerLevel l,Path dir)throws Exception {var storage=net.walksanator.hexdim.HexxyDimensions.INSTANCE.getSTORAGE().get();check(loadedProgress==3,"saved partial carving restored before native ticks actual="+loadedProgress);var focus=loadItem(dir,"room-focus.dat",l);var iota=(net.walksanator.hexdim.iotas.RoomIota)HexAPI.instance().findIotaHolder(focus).readIota();var room=storage.getAll().get(iota.getPay().getFirst());check(room.getKey().toString().equals(Files.readString(dir.resolve("room-key.txt")))&&room.isDone()&&room.getBlocksCarved()==8,"room key/native saved state and resumed carving complete");check(storage.getWorld().getBlockState(new BlockPos(room.getX(),0,room.getY())).isAir(),"actual carved blocks persist");
 var adv=l.getServer().getAdvancements().get(Identifier.parse("hexcasting:enlightenment"));for(var c:adv.value().criteria().keySet())p.getAdvancements().award(adv,c);check(top(cast(p,List.of(iota,new Vec3Iota(new Vec3(room.getX(),0,room.getY()))),pattern("dim/rel/to"),true)).equals(pos(0,0,0)),"registered room relative conversion after restart");var legacyTag=iota.serialize();var legacy=net.walksanator.hexdim.iotas.IotaTypes.INSTANCE.getLEGACY_ENTRY_IOTA_TYPE().codec().codec().parse(NbtOps.INSTANCE,legacyTag).getOrThrow();check(legacy.getPermissions().equals(List.of(true,false,false)),"legacy entry codec retains read-only permission semantics");}
 void behavior(ServerPlayer p,ServerLevel l)throws Exception {fund(p);var adv=l.getServer().getAdvancements().get(Identifier.parse("hexcasting:enlightenment"));for(var c:adv.value().criteria().keySet())p.getAdvancements().award(adv,c);var storage=net.walksanator.hexdim.HexxyDimensions.INSTANCE.getSTORAGE().get();var room=storage.mallocRoom(new kotlin.Pair<>(2,2),2);for(int i=0;i<12&&!room.isDone();i++)storage.carveRoomTick();var iota=new net.walksanator.hexdim.iotas.RoomIota(new kotlin.Pair<>(storage.getAll().indexOf(room),room.getKey()));var vm=cast(p,List.of(iota),pattern("dim/cast/activate"),true);check(vm.getImage().getStack().isEmpty(),"activation consumes its actual room argument");var high=new BlockPos(room.getX(),room.getHeight()+20,room.getY());storage.getWorld().setBlockAndUpdate(high,Blocks.GOLD_BLOCK.defaultBlockState());var result=vm.queueExecuteAndWrapIotas(List.of(action(HexActions.ESCAPE),new Vec3Iota(Vec3.atCenterOf(high)),action(HexActions.BREAK_BLOCK)),storage.getWorld());check(!result.getResolutionType().getSuccess()&&storage.getWorld().getBlockState(high).is(Blocks.GOLD_BLOCK),"activated room rejects actual spell outside its vertical carving bounds");
 var inside=new BlockPos(room.getX(),0,room.getY());storage.getWorld().setBlockAndUpdate(inside,Blocks.GOLD_BLOCK.defaultBlockState());fund(p);var inner=vm.queueExecuteAndWrapIotas(List.of(action(HexActions.ESCAPE),new Vec3Iota(Vec3.atCenterOf(inside)),action(HexActions.BREAK_BLOCK)),storage.getWorld());check(inner.getResolutionType().getSuccess()&&storage.getWorld().getBlockState(inside).isAir(),"activated room executes actual in-bounds base spell");
 var off=vm.queueExecuteAndWrapIotas(List.of(new PatternIota(pattern("dim/cast/deactivate"))),storage.getWorld());check(off.getResolutionType().getSuccess()&&vm.getEnv().getWorld()==l,"deactivation restores original casting world");
 var readonly=(net.walksanator.hexdim.iotas.RoomIota)top(cast(p,List.of(iota,new DoubleIota(2)),pattern("dim/perm/remove"),true));var denied=cast(p,List.of(readonly),pattern("dim/cast/activate"),false);check(denied.getImage().getStack().size()==1&&denied.getImage().getStack().getFirst() instanceof GarbageIota,"permission rejection marks the actual argument without internal index exception");check(new net.walksanator.hexdim.iotas.RoomIota(iota.getPay(),null,List.of(true)).getPermissions().equals(List.of(true,true,true)),"short legacy permission list fills missing original defaults");
 var pig=EntityTypes.PIG.create(l,EntitySpawnReason.COMMAND);pig.setPos(6,81,5);l.addFreshEntity(pig);var uuid=pig.getUUID();fund(p);cast(p,List.of(iota,new EntityIota(pig)),pattern("dim/kidnap"),true);var transported=storage.getWorld().getEntity(uuid);check(transported!=null&&transported.position().equals(iota.getTeleportPosition()),"registered entity teleport enters actual pocket room retaining UUID");
 var active=cast(p,List.of(iota),pattern("dim/cast/activate"),true);var exit=active.queueExecuteAndWrapIotas(List.of(action(HexActions.ESCAPE),new EntityIota(transported),new PatternIota(pattern("dim/kick"))),storage.getWorld());check(exit.getResolutionType().getSuccess()&&l.getEntity(uuid)!=null,"registered banishment returns real entity to overworld");
}
 void integration(ServerPlayer p,ServerLevel l)throws Exception {fund(p);var adv=l.getServer().getAdvancements().get(Identifier.parse("hexcasting:enlightenment"));for(var c:adv.value().criteria().keySet())p.getAdvancements().award(adv,c);var storage=net.walksanator.hexdim.HexxyDimensions.INSTANCE.getSTORAGE().get();var room=storage.mallocRoom(new kotlin.Pair<>(2,2),2);for(int i=0;i<12&&!room.isDone();i++)storage.carveRoomTick();var iota=new net.walksanator.hexdim.iotas.RoomIota(new kotlin.Pair<>(storage.getAll().indexOf(room),room.getKey()));var target=new BlockPos(room.getX(),0,room.getY());storage.getWorld().setBlockAndUpdate(target,Blocks.GOLD_BLOCK.defaultBlockState());
 var gun=new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("hex_machina:hex_gun")));var bullet=new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("hex_machina:amethyst_bullet")));var code=new ListIota(List.of(action(HexActions.ESCAPE),iota,new PatternIota(pattern("dim/cast/activate")),action(HexActions.ESCAPE),new Vec3Iota(Vec3.atCenterOf(target)),action(HexActions.BREAK_BLOCK),new PatternIota(pattern("dim/cast/deactivate"))));check(HexAPI.instance().findIotaHolder(bullet).writeIota(code,false),"real gun bullet accepts typed room continuation");var slots=new ArrayList<ItemStack>(Collections.nCopies(6,ItemStack.EMPTY));slots.set(0,bullet);com.hakimen.hex_machina.common.items.GunData.bullets(gun,slots);p.setItemInHand(InteractionHand.MAIN_HAND,gun);gun.getItem().use(l,p,InteractionHand.MAIN_HAND);check(storage.getWorld().getBlockState(target).isAir()&&p.level()==l,"actual HexMachina gun activates Hexxy room, executes remote base spell and deactivates");}
 void started(ServerStartedEvent event){var dir=FMLPaths.GAMEDIR.get();try{var l=event.getServer().overworld();var p=new ServerPlayer(event.getServer(),l,new com.mojang.authlib.GameProfile(UUID.fromString("87cf7ab5-df28-49fe-8b30-a968b337c016"),"HexdimFixture"),ClientInformation.createDefault());p.connection=FakePlayerFactory.getMinecraft(l).connection;p.connection.markClientLoaded();p.setPos(5,81,5);l.addNewPlayer(p);if(dir.getFileName().toString().contains("integration"))integration(p,l);else if(dir.getFileName().toString().contains("behavior"))behavior(p,l);else if(Files.exists(dir.resolve("room-focus.dat")))restart(p,l,dir);else first(p,l,dir);Files.writeString(dir.resolve("acceptance-result.txt"),"PASS "+Files.readString(dir.resolve("expected-token.txt")));org.slf4j.LoggerFactory.getLogger("HexdimAcceptance").info("HEXDIM ACCEPTANCE PASS");}catch(Throwable t){org.slf4j.LoggerFactory.getLogger("HexdimAcceptance").error("HEXDIM ACCEPTANCE FAIL",t);try{Files.writeString(dir.resolve("acceptance-result.txt"),"FAIL "+t);}catch(Exception ignored){}}finally{event.getServer().halt(false);}}
}
