package io.github.real_septicake.hexthings.mixin;
import at.petrak.hexcasting.api.casting.eval.ExecutionClientView;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.real_septicake.hexthings.HexthingsImageComponents;
import io.github.real_septicake.hexthings.mixin_interface.ECVMixinInterface;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value=at.petrak.hexcasting.api.casting.eval.vm.CastingVM.class,remap=false)
public class CastingVMMixin {
 @Shadow private CastingImage image;
 @ModifyReturnValue(method="queueExecuteAndWrapIotas",at=@At("RETURN"))
 private ExecutionClientView hexthings$depthView(ExecutionClientView view){
  var result=new ExecutionClientView(view.isStackClear()&&image.getComponent(HexthingsImageComponents.PREVIOUS.get())==null,view.getResolutionType(),view.getStackDescs(),view.getRavenmind());
  Integer depth=image.getComponent(HexthingsImageComponents.DEPTH.get());
  ((ECVMixinInterface)(Object)result).hexThings$setDepth(depth==null?0:depth);return result;
 }
}
