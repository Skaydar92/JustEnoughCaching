package dev.justenoughcaching;
@net.minecraftforge.fml.common.Mod("recipewire")
public final class JustEnoughCaching {
    public JustEnoughCaching() {
        String mode=System.getProperty("jec.benchmark","off");
        if(mode.equals("baseline") || mode.equals("enabled")) {
            if(net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) ClientTiming.register();
            if(mode.equals("baseline")) return;
        }
        new dev.recipewire.RecipeWire();
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            new dev.jeicache.JEICache();
            new dev.jeioptimizer.JEIOptimizer();
        }
    }
}
