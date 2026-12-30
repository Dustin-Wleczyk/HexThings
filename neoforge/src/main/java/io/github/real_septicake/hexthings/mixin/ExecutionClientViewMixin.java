package io.github.real_septicake.hexthings.mixin;
import at.petrak.hexcasting.api.casting.eval.ExecutionClientView;
import io.github.real_septicake.hexthings.mixin_interface.ECVMixinInterface;
import io.github.real_septicake.hexthings.network.DepthCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=ExecutionClientView.class,remap=false)
public class ExecutionClientViewMixin implements ECVMixinInterface {
 @Unique private int hexthings$depth;
 @Shadow @Final @Mutable private static StreamCodec<RegistryFriendlyByteBuf,ExecutionClientView> STREAM_CODEC;
 public void hexThings$setDepth(int depth){this.hexthings$depth=depth;}
 public int hexThings$getDepth(){return hexthings$depth;}
 @Inject(method="<clinit>",at=@At("RETURN"))
 private static void hexthings$depthCodec(CallbackInfo ci){STREAM_CODEC=DepthCodec.wrap(STREAM_CODEC);}
}
