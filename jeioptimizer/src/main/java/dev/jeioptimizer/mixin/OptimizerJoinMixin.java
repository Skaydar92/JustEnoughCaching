package dev.jeioptimizer.mixin;
import dev.jeioptimizer.OptimizerSession;
import dev.jeioptimizer.JerOverlap;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="mezz.jei.forge.startup.StartEventObserver",remap=false,priority=950)
abstract class OptimizerJoinMixin {
    @Shadow private static Connection getCurrentConnection(){throw new AssertionError();}
    @Inject(method="onRecipesUpdatedEvent",at=@At("HEAD"))
    private void optimizer$early(CallbackInfo ci){
        var c=getCurrentConnection();
        if(c!=null)JerOverlap.onRecipes(c.channel());
    }
    @Inject(method="startIfReady()V",at=@At(value="INVOKE",
        target="Lmezz/jei/forge/startup/StartEventObserver;transitionState(Lmezz/jei/forge/startup/StartEventObserver$State;)V"))
    private void optimizer$begin(CallbackInfo ci){
        var c=getCurrentConnection();
        if(c!=null)OptimizerSession.begin(c.channel());
    }
    @Inject(method="startIfReady()V",at=@At("RETURN"))
    private void optimizer$finish(CallbackInfo ci){OptimizerSession.finish();}
    @Inject(method="lambda$register$1",at=@At("HEAD"))
    private void optimizer$leave(CallbackInfo ci){OptimizerSession.finish();JerOverlap.finish();}
}
