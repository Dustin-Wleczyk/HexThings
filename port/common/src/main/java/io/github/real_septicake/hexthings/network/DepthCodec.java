package io.github.real_septicake.hexthings.network;
import at.petrak.hexcasting.api.casting.eval.ExecutionClientView;
import io.github.real_septicake.hexthings.mixin_interface.ECVMixinInterface;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
public final class DepthCodec {
 private DepthCodec() {}
 public static StreamCodec<RegistryFriendlyByteBuf,ExecutionClientView> wrap(StreamCodec<RegistryFriendlyByteBuf,ExecutionClientView> original) {
  return new StreamCodec<>() {
   public ExecutionClientView decode(RegistryFriendlyByteBuf buf) {var view=original.decode(buf);((ECVMixinInterface)(Object)view).hexThings$setDepth(buf.readVarInt());return view;}
   public void encode(RegistryFriendlyByteBuf buf,ExecutionClientView view) {original.encode(buf,view);buf.writeVarInt(((ECVMixinInterface)(Object)view).hexThings$getDepth());}
  };
 }
}
