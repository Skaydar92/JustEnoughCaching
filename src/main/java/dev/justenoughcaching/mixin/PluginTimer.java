package dev.justenoughcaching.mixin;
import dev.justenoughcaching.Benchmark;
import java.util.List;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="mezz.jei.library.load.PluginCaller",remap=false)
abstract class PluginTimer {
    @Redirect(method="callOnPlugins",at=@At(value="INVOKE",target="Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private static void jec$timePlugin(Consumer<Object> call,Object plugin,String phase,List<?> plugins,Consumer<?> original){
        if(!"Registering recipes".equals(phase)){call.accept(plugin);return;}
        long start=System.nanoTime();
        try {call.accept(plugin);}
        finally {Benchmark.plugin(plugin.getClass().getName(),System.nanoTime()-start);}
    }
}
