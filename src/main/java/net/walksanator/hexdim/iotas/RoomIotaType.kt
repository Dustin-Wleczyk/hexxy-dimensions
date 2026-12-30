package net.walksanator.hexdim.iotas
import at.petrak.hexcasting.api.casting.iota.IotaType
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.world.phys.Vec3
import java.nio.ByteBuffer
open class RoomIotaType(private val legacy:Boolean=false):IotaType<RoomIota>() {
 private val DATA:com.mojang.serialization.MapCodec<RoomIota> = RecordCodecBuilder.mapCodec {i->i.group(
 Codec.INT.fieldOf("idx").forGetter<RoomIota>{it.pay.first},Codec.INT.fieldOf("key").forGetter<RoomIota>{it.pay.second},
 Codec.BOOL.optionalFieldOf("doOffset",false).forGetter<RoomIota>{it.spawnpos!=null},
 Codec.DOUBLE.optionalFieldOf("ox",0.0).forGetter<RoomIota>{it.spawnpos?.x?:0.0},Codec.DOUBLE.optionalFieldOf("oy",0.0).forGetter<RoomIota>{it.spawnpos?.y?:0.0},Codec.DOUBLE.optionalFieldOf("oz",0.0).forGetter<RoomIota>{it.spawnpos?.z?:0.0},
 Codec.BYTE_BUFFER.optionalFieldOf("permissions",ByteBuffer.wrap(byteArrayOf(1,1,1))).forGetter<RoomIota>{ByteBuffer.wrap(it.permissions.map{p->if(p)1.toByte() else 0.toByte()}.toByteArray())}
 ).apply(i){idx,key,offset,x,y,z,perms->val bytes=perms.duplicate();val flags=mutableListOf<Boolean>();while(bytes.hasRemaining())flags.add(bytes.get()>0);RoomIota(idx to key,if(offset)Vec3(x,y,z)else null,if(legacy)listOf(true,false,false)else flags)} }
 override fun codec()=DATA
 override fun streamCodec():net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,RoomIota> = object:net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,RoomIota>{
 override fun encode(b:net.minecraft.network.RegistryFriendlyByteBuf,v:RoomIota){b.writeVarInt(v.pay.first);b.writeInt(v.pay.second);b.writeBoolean(v.spawnpos!=null);v.spawnpos?.let{b.writeDouble(it.x);b.writeDouble(it.y);b.writeDouble(it.z)};b.writeVarInt(v.permissions.size);v.permissions.forEach{b.writeBoolean(it)}}
 override fun decode(b:net.minecraft.network.RegistryFriendlyByteBuf):RoomIota {val idx=b.readVarInt();val key=b.readInt();val pos=if(b.readBoolean())Vec3(b.readDouble(),b.readDouble(),b.readDouble())else null;val count=b.readVarInt();require(count in 0..3);val permissions=List(count){b.readBoolean()};return RoomIota(idx to key,pos,if(legacy)listOf(true,false,false)else permissions)}
 }
 override fun color()=if(legacy)0xff6ebe6e.toInt()else 0xffbe64be.toInt()
}
object PermissionStrings {val field=listOf("R","W","X");val defaults=listOf(true,true,true)}
fun List<Boolean>.toPermissionString()=take(3).mapIndexed{idx,value->if(value)PermissionStrings.field[idx]else "-"}.joinToString("")
fun List<Boolean>.setPermision(bit:String,value:Boolean)=toMutableList().also{it[PermissionStrings.field.indexOf(bit)]=value}.toList()
