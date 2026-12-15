package dev.justenoughcaching.mixin;
import dev.justenoughcaching.Benchmark;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="mezz.jei.library.startup.JeiStarter",remap=false,priority=1100)
abstract class StarterTimer {
    @Inject(method="start()V",at=@At("HEAD"))
    private void jec$beginStarter(CallbackInfo ci){ Benchmark.begin("jei"); }
    @Inject(method="start()V",at=@At("RETURN"))
    private void jec$endStarter(CallbackInfo ci){ Benchmark.end("jei"); }
}
