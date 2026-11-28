package io.github.real_septicake.hexthings.mixin;
import at.petrak.hexcasting.api.casting.eval.ExecutionClientView;
import at.petrak.hexcasting.client.gui.GuiSpellcasting;
import at.petrak.hexcasting.client.render.*;
import io.github.real_septicake.hexthings.mixin_interface.ECVMixinInterface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=GuiSpellcasting.class,remap=false)
public abstract class GuiSpellcastingMixin {
 @Unique private int hexthings$depth;
 @Invoker("drawBox") protected abstract void hexthings$drawBox(PatternMesh mesh,float x,float y,float w,float h,float leftMargin);
 @Inject(method="recvServerUpdate",at=@At("TAIL"))
 private void hexthings$receive(ExecutionClientView info,int index,CallbackInfo ci){hexthings$depth=((ECVMixinInterface)(Object)info).hexThings$getDepth();}
 @Inject(method="extractRenderState",at=@At("TAIL"))
 private void hexthings$render(GuiGraphicsExtractor graphics,int x,int y,float partialTick,CallbackInfo ci){
  if(hexthings$depth<=0)return;
  var font=Minecraft.getInstance().font;var label="Introjection Depth: "+hexthings$depth;
  int width=font.width(label);int center=((GuiSpellcasting)(Object)this).width/2;
  var mesh=new PatternMesh();hexthings$drawBox(mesh,center-width/2f-4,6,width+7,16,2.5f);GuiPatternMesh.submit(graphics,mesh);
  graphics.text(font,label,center-width/2,10,0xffffffff);
 }
}
