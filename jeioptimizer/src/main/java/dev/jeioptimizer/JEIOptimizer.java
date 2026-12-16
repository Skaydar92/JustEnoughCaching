package dev.jeioptimizer;
public final class JEIOptimizer {
    public JEIOptimizer(){
        Settings.load();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(JEIOptimizer::login);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(JEIOptimizer::logout);
        
        org.slf4j.LoggerFactory.getLogger("jeioptimizer").info("JEIOptimizer 0.19.0-alpha.1 loaded");
    }
    private static void login(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn event){
        if(!Settings.flag("recipewire.noLoginJer") && event.getConnection()!=null)
            JerOverlap.onLogin(event.getConnection().channel());
    }
    private static void logout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event){
        JerOverlap.finish();
    }
}
