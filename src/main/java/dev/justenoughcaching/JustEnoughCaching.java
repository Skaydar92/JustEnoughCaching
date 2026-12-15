package dev.justenoughcaching;
@net.minecraftforge.fml.common.Mod("recipewire")
public final class JustEnoughCaching {
    public JustEnoughCaching() {
        new dev.recipewire.RecipeWire();
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            new dev.jeicache.JEICache();
            new dev.jeioptimizer.JEIOptimizer();
        }
    }
}
