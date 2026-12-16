package dev.jeicache;
public final class JEICache {
    public JEICache(){
        Settings.load();
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            DiskCache.preload();
            DiskCache.prepare();
        }
        org.slf4j.LoggerFactory.getLogger("jeicache").info("JEICache 0.17.0-alpha.1 loaded");
    }
}
