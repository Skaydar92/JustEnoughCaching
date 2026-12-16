package dev.justenoughcaching.mixin;

import dev.justenoughcaching.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.gregtechceu.gtceu.api.gui.widget.PatternPreviewWidget",remap=false)
abstract class PatternDropsMixin {
    @Unique private PatternDrops optimizer$drops;
    @Inject(method="initializePattern",at=@At("HEAD"))
    private void optimizer$shapeStart(CallbackInfoReturnable<?> ci){Benchmark.begin("gt_shapes");}
    @Inject(method="initializePattern",at=@At("RETURN"))
    private void optimizer$shapeEnd(CallbackInfoReturnable<?> ci){Benchmark.end("gt_shapes");}
    @Inject(method="gatherBlockDrops",at=@At("HEAD"))
    private void optimizer$begin(CallbackInfoReturnable<?> ci){
        Benchmark.begin("gt_drops");
        optimizer$drops=PatternDrops.open();
    }
    @Redirect(method="gatherBlockDrops",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/Block;m_7397_(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack optimizer$pick(Block block,BlockGetter world,BlockPos pos,BlockState state){
        return optimizer$drops==null?block.m_7397_(world,pos,state):optimizer$drops.pick(block,world,pos,state);
    }
    @Inject(method="gatherBlockDrops",at=@At("RETURN"))
    private void optimizer$end(CallbackInfoReturnable<?> ci){
        if(optimizer$drops!=null)optimizer$drops.finish();
        optimizer$drops=null;
        Benchmark.end("gt_drops");
    }
}
