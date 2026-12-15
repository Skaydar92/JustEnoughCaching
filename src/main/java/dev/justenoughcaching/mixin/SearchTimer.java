package dev.justenoughcaching.mixin;
import dev.justenoughcaching.Benchmark;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="mezz.jei.common.search.LuceneSearchStorage",remap=false,priority=1100)
abstract class SearchTimer {
    @Inject(method="refresh",at=@At("HEAD"))
    private void jec$beginSearch(CallbackInfo ci){ Benchmark.begin("search"); }
    @Inject(method="refresh",at=@At("RETURN"))
    private void jec$endSearch(CallbackInfo ci){ Benchmark.end("search"); }
}
