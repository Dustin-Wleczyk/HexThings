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
import io.github.real_septicake.hexthings.HexthingsImageComponents;
import io.github.real_septicake.hexthings.casting.iota.DictIota;
import io.github.real_septicake.hexthings.mixin_interface.ECVMixinInterface;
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

@Mod("hexthings_acceptance")
public final class HexthingsAcceptance {
 public HexthingsAcceptance(){
  NeoForge.EVENT_BUS.addListener((ServerStartedEvent e)->{e.getServer().overworld().setChunkForced(0,0,true);e.getServer().overworld().getChunk(0,0);});
  NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e)->{if(e.getServer().getTickCount()==10)started(new ServerStartedEvent(e.getServer()));});
 }
 static void check(boolean b,String m){if(!b)throw new IllegalStateException(m);}
 @SuppressWarnings("unchecked") static Registry<ActionRegistryEntry> actions(){return (Registry<ActionRegistryEntry>)BuiltInRegistries.REGISTRY.getValue(HexRegistries.ACTION.identifier());}
 static HexPattern pattern(String id){var e=actions().getValue(Identifier.fromNamespaceAndPath("hexthings",id));check(e!=null,"registered "+id);return e.prototype();}
 static CastingImage image(List<Iota> stack){return new CastingImage(TreeList.from(stack),0,TreeList.empty(),false,false,0,Map.of());}
 static CastingVM run(ServerPlayer p,CastingImage image,List<Iota> program,boolean success){var vm=new CastingVM(image,new StaffCastEnv(p,InteractionHand.MAIN_HAND));var result=vm.queueExecuteAndWrapIotas(program,p.level());check(result.getResolutionType().getSuccess()==success,"VM resolution "+result.getResolutionType()+" program="+program);return vm;}
 static CastingVM cast(ServerPlayer p,List<Iota> stack,HexPattern pattern,boolean success){return run(p,image(stack),List.of(new PatternIota(pattern)),success);}
 static Iota top(CastingVM vm){return vm.getImage().getStack().getLast();}
 static ListIota list(double... values){return new ListIota(Arrays.stream(values).mapToObj(v->(Iota)new DoubleIota(v)).toList());}
 static void numbers(Iota actual,double... expected){check(actual instanceof ListIota,"list result");var a=((ListIota)actual).getList();check(a.size()==expected.length,"list size "+a);for(int i=0;i<expected.length;i++)check(a.get(i).equals(new DoubleIota(expected[i])),"ordered list element "+i);}
 void cases(ServerPlayer p,ServerLevel level)throws Exception {
  var dict=(DictIota)top(cast(p,List.of(),pattern("empty_dict"),true));
  var key=new DoubleIota(2);var value=new DoubleIota(42);
  check(top(cast(p,List.of(dict,key,value),Arithmetic.REPLACE,true))==dict,"replace preserves mutable identity");
  check(top(cast(p,List.of(dict,key),Arithmetic.INDEX_OF,true)).equals(value),"dictionary index");
  numbers(top(cast(p,List.of(dict),pattern("dict_keys"),true)),2);
  numbers(top(cast(p,List.of(dict),pattern("dict_vals"),true)),42);
  check(((ListIota)top(cast(p,List.of(dict),pattern("dict_ents"),true))).getList().size()==1,"dictionary entries");
  var ops=RegistryOps.create(NbtOps.INSTANCE,level.registryAccess());
  var encoded=IotaType.TYPED_CODEC.encodeStart(ops,dict).getOrThrow();
  var restored=(DictIota)IotaType.TYPED_CODEC.parse(ops,encoded).getOrThrow();check(restored.get(key).equals(value),"native dictionary NBT roundtrip");
  var disk=FMLPaths.GAMEDIR.get().resolve("dictionary.dat");NbtIo.writeCompressed((CompoundTag)encoded,disk);var fromDisk=(DictIota)IotaType.TYPED_CODEC.parse(ops,NbtIo.readCompressed(disk,NbtAccounter.unlimitedHeap())).getOrThrow();check(fromDisk.get(key).equals(value),"native dictionary compressed disk roundtrip");
  var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),level.registryAccess());try{IotaType.TYPED_STREAM_CODEC.encode(buf,dict);var wire=(DictIota)IotaType.TYPED_STREAM_CODEC.decode(buf);check(wire.get(key).equals(value)&&buf.readableBytes()==0,"typed dictionary network roundtrip");}finally{buf.release();}
  var removed=cast(p,List.of(dict,key),Arithmetic.REMOVE,true);check(top(removed).equals(value)&&dict.getMap().isEmpty(),"dictionary remove returns value and mutates");
  cast(p,List.of(dict,new GarbageIota(),value),Arithmetic.REPLACE,false);
  numbers(top(cast(p,List.of(list(1,2,3),new DoubleIota(2)),pattern("uiua_take"),true)),1,2);
  numbers(top(cast(p,List.of(list(1,2,3),new DoubleIota(1)),pattern("uiua_drop"),true)),2,3);
  numbers(top(cast(p,List.of(list(1,2,3),new DoubleIota(1)),pattern("uiua_rotate"),true)),3,1,2);
  numbers(top(cast(p,List.of(list(0,4,0,5)),pattern("uiua_where"),true)),1,3);
  numbers(top(cast(p,List.of(list(1,2,3),new DoubleIota(1),list(8,9)),pattern("insert"),true)),1,8,9,3);
  numbers(top(cast(p,List.of(new DoubleIota(1),new DoubleIota(4),new NullIota()),pattern("make_range"),true)),1,2,3);
  cast(p,List.of(new DoubleIota(1),new DoubleIota(4),new DoubleIota(0)),pattern("make_range"),false);
  check(((ListIota)top(cast(p,List.of(list(1,2),list(3,4)),Arithmetic.MUL,true))).getList().size()==2,"list zip arithmetic");
  check(((ListIota)top(cast(p,List.of(list(1,2),list(3,4)),Arithmetic.DIV,true))).getList().size()==4,"list product arithmetic");
  cast(p,List.of(),pattern("requote"),false);cast(p,List.of(),pattern("unquote"),false);
  var suspended=run(p,new CastingImage(),List.of(new PatternIota(HexActions.OPEN_PAREN.value().prototype()),new DoubleIota(7),new PatternIota(pattern("unquote"))),true);
  check(suspended.getImage().getComponent(HexthingsImageComponents.PREVIOUS.get())!=null,"unquote stores actual previous image");
  var view=suspended.queueExecuteAndWrapIotas(List.of(),level);
  check(!view.isStackClear()&&((ECVMixinInterface)(Object)view).hexThings$getDepth()==1,"mixin keeps suspended empty stack active and exposes depth");
  var packet=new RegistryFriendlyByteBuf(Unpooled.buffer(),level.registryAccess());try{MsgNewSpellPatternS2C.STREAM_CODEC.encode(packet,new MsgNewSpellPatternS2C(view,17));var decoded=MsgNewSpellPatternS2C.STREAM_CODEC.decode(packet);check(decoded.index()==17&&((ECVMixinInterface)(Object)decoded.info()).hexThings$getDepth()==1&&packet.readableBytes()==0,"actual base packet preserves depth/index and consumes bytes");}finally{packet.release();}
  var saved=CastingImage.getCODEC().encodeStart(ops,suspended.getImage()).getOrThrow();var resumedImage=CastingImage.getCODEC().parse(ops,saved).getOrThrow();check(resumedImage.getComponent(HexthingsImageComponents.PREVIOUS.get())!=null,"previous-image component codec");
  var supplied=new CastingImage(TreeList.from(List.of(new DoubleIota(8))),resumedImage.getParenCount(),resumedImage.getParenthesized(),false,false,resumedImage.getOpsConsumed(),resumedImage.getComponents());
  var resumed=run(p,supplied,List.of(new PatternIota(pattern("requote")),new PatternIota(HexActions.CLOSE_PAREN.value().prototype())),true);
  numbers(top(resumed),7,8);check(resumed.getImage().getComponent(HexthingsImageComponents.PREVIOUS.get())==null,"requote restores original outer image");
 }
 void crossAddon(ServerPlayer p,ServerLevel level) {
  if(!net.neoforged.fml.ModList.get().isLoaded("hexcellular"))return;
  check(net.neoforged.fml.ModList.get().isLoaded("pregxxy")&&net.neoforged.fml.ModList.get().isLoaded("hexflow"),"all four real mod identities loaded");
  java.util.function.BiFunction<String,String,HexPattern> pat=(ns,id)->actions().getValue(Identifier.fromNamespaceAndPath(ns,id)).prototype();
  p.getInventory().add(new net.minecraft.world.item.ItemStack(at.petrak.hexcasting.common.lib.HexItems.CHARGED_AMETHYST.get(),64));
  var created=cast(p,List.of(),pat.apply("hexcellular","create_property"),true);var property=top(created);
  cast(p,List.of(property,new DoubleIota(56)),pat.apply("hexcellular","set_property"),true);
  check(top(cast(p,List.of(property),pat.apply("hexcellular","observe_property"),true)).equals(new DoubleIota(56)),"Hexcellular works under HexThings VM mixin");
  var view=created.queueExecuteAndWrapIotas(List.of(),level);var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),level.registryAccess());
  try{MsgNewSpellPatternS2C.STREAM_CODEC.encode(buf,new MsgNewSpellPatternS2C(view,23));var decoded=MsgNewSpellPatternS2C.STREAM_CODEC.decode(buf);check(decoded.index()==23&&decoded.info().getStackDescs().getFirst().equals(property)&&buf.readableBytes()==0,"Hexcellular iota crosses actual depth-extended base packet");}finally{buf.release();}
  var cow=net.minecraft.world.entity.EntityTypes.COW.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);cow.setPos(0,80,0);cow.setAge(-24000);check(level.addFreshEntity(cow),"owned cow fixture");p.setPos(0,80,0);
  check(top(cast(p,List.of(new EntityIota(cow)),pat.apply("pregxxy","get_age"),true)).equals(new DoubleIota(-24000)),"Heartxxy age under VM mixin");
  cast(p,List.of(new EntityIota(cow)),pat.apply("pregxxy","nurture"),true);check(cow.getAge()>-24000,"Heartxxy real nurture under VM mixin");
  numbers(top(cast(p,List.of(new ListIota(List.of()),list(3,1,2)),pat.apply("hexflow","sort_by/key"),true)),1,2,3);
  org.slf4j.LoggerFactory.getLogger("HexthingsAcceptance").info("FOUR_ADDON CROSS ACCEPTANCE PASS");
 }
 private void dictionaryRestart(ServerPlayer caster, ServerLevel world, Path profile) throws Exception {
  var position = new net.minecraft.core.BlockPos(6, 82, 6);
  var savedImage = profile.resolve("nested-image.dat");
  boolean restoring = Files.exists(savedImage);
  var ops = RegistryOps.create(NbtOps.INSTANCE, world.registryAccess());
  var key = new DoubleIota(27);
  var nestedKey = new DoubleIota(5);
  var innerValue = new DoubleIota(731);

  if (!restoring) {
   var inner = (DictIota) top(cast(caster, List.of(), pattern("empty_dict"), true));
   cast(caster, List.of(inner, nestedKey, innerValue), Arithmetic.REPLACE, true);
   var outer = (DictIota) top(cast(caster, List.of(), pattern("empty_dict"), true));
   cast(caster, List.of(outer, key, inner), Arithmetic.REPLACE, true);
   var blacklisted = new GarbageIota();
   cast(caster, List.of(outer, blacklisted, new DoubleIota(999)), Arithmetic.REPLACE, false);
   check(!outer.getMap().containsKey(DictIota.Companion.keyString(blacklisted)),
       "dictionary arithmetic rejects a blacklisted type before mutating the map");
   // Seed a tagged key directly so the restore also exercises the decoder's filter.
   outer.set(blacklisted, new DoubleIota(999));
   var focus = new net.minecraft.world.item.ItemStack(at.petrak.hexcasting.common.lib.HexItems.FOCUS.get());
   check(at.petrak.hexcasting.api.HexAPI.instance().findIotaHolder(focus).writeIota(outer, false),
       "original dictionary writes into a real base focus");
   world.setBlockAndUpdate(position, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
   ((net.minecraft.world.level.block.entity.ChestBlockEntity) world.getBlockEntity(position)).setItem(0, focus);

   var open = new PatternIota(HexActions.OPEN_PAREN.value().prototype());
   var unquote = new PatternIota(pattern("unquote"));
   var outerQuote = run(caster, new CastingImage(), List.of(open, new DoubleIota(7), unquote), true);
   var suspended = run(caster, outerQuote.getImage(), List.of(open, new DoubleIota(8), unquote), true);
   var view = suspended.queueExecuteAndWrapIotas(List.of(), world);
   check(!view.isStackClear() && ((ECVMixinInterface) (Object) view).hexThings$getDepth() == 2,
       "two real nested unquotes preserve both suspended levels");
   var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
   try {
    MsgNewSpellPatternS2C.STREAM_CODEC.encode(buffer, new MsgNewSpellPatternS2C(view, 42));
    var packet = MsgNewSpellPatternS2C.STREAM_CODEC.decode(buffer);
    check(packet.index() == 42 && ((ECVMixinInterface) (Object) packet.info()).hexThings$getDepth() == 2
        && buffer.readableBytes() == 0, "native client-bound message keeps exact nested depth");
   } finally {
    buffer.release();
   }
   NbtIo.writeCompressed((CompoundTag) CastingImage.getCODEC().encodeStart(ops, suspended.getImage()).getOrThrow(), savedImage);
  } else {
   var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) world.getBlockEntity(position);
   var outer = at.petrak.hexcasting.api.HexAPI.instance().findIotaHolder(chest.getItem(0)).readIota();
   check(outer instanceof DictIota && ((DictIota) outer).getMap().size() == 1
       && !((DictIota) outer).getMap().containsKey(DictIota.Companion.keyString(new GarbageIota())),
       "second JVM discards the persisted blacklisted dictionary key");
   var inner = top(cast(caster, List.of(outer, key), Arithmetic.INDEX_OF, true));
   check(inner instanceof DictIota && top(cast(caster, List.of(inner, nestedKey), Arithmetic.INDEX_OF, true))
       .equals(innerValue), "second JVM queries the exact nested native focus dictionary");
   var removed = top(cast(caster, List.of(inner, nestedKey), Arithmetic.REMOVE, true));
   check(removed.equals(innerValue) && ((DictIota) inner).getMap().isEmpty(),
       "original dictionary mutation works on the restored holder");

   var stored = CastingImage.getCODEC().parse(ops, NbtIo.readCompressed(savedImage, NbtAccounter.unlimitedHeap())).getOrThrow();
   var supplied = new CastingImage(TreeList.from(List.of(new DoubleIota(9))), stored.getParenCount(),
       stored.getParenthesized(), false, false, stored.getOpsConsumed(), stored.getComponents());
   var requote = new PatternIota(pattern("requote"));
   var close = new PatternIota(HexActions.CLOSE_PAREN.value().prototype());
   var resumedInner = run(caster, supplied, List.of(requote, close), true);
   var resumed = run(caster, resumedInner.getImage(), List.of(requote, close), true);
   var outerList = ((ListIota) top(resumed)).getList();
   check(outerList.size() == 2 && outerList.getFirst().equals(new DoubleIota(7)),
       "restored outer quote retains its original first datum");
   numbers(outerList.getLast(), 8, 9);
   check(resumed.getImage().getComponent(HexthingsImageComponents.PREVIOUS.get()) == null,
       "both restored quote levels completed");
  }

  var invalid = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
  try {
   invalid.writeVarInt(1025);
   try {
    DictIota.Companion.getTYPE().streamCodec().decode(invalid);
    throw new AssertionError("oversized dictionary wire entry count was accepted");
   } catch (IllegalArgumentException expected) {
    check("dictionary entry count".equals(expected.getMessage()), "oversized dictionary is rejected by its own codec");
   }
  } finally {
   invalid.release();
  }
  Files.writeString(profile.resolve("acceptance-result.txt"), "PASS " + Files.readString(profile.resolve("expected-token.txt")));
  org.slf4j.LoggerFactory.getLogger("HexthingsAcceptance")
      .info(restoring ? "HEXTHINGS DICTIONARY RESTART PASS" : "HEXTHINGS DICTIONARY CAPTURE PASS");
 }

 void started(ServerStartedEvent event){var dir=FMLPaths.GAMEDIR.get();try{var level=event.getServer().overworld();var p=FakePlayerFactory.getMinecraft(level);if(dir.getFileName().toString().contains("dictionary-restart")){dictionaryRestart(p,level,dir);return;}cases(p,level);crossAddon(p,level);Files.writeString(dir.resolve("acceptance-result.txt"),"PASS "+Files.readString(dir.resolve("expected-token.txt")));org.slf4j.LoggerFactory.getLogger("HexthingsAcceptance").info("HEXTHINGS ACCEPTANCE PASS");}catch(Throwable t){org.slf4j.LoggerFactory.getLogger("HexthingsAcceptance").error("HEXTHINGS ACCEPTANCE FAIL",t);try{Files.writeString(dir.resolve("acceptance-result.txt"),"FAIL "+t);}catch(Exception ignored){}}finally{event.getServer().halt(false);}}
}
