package dev.jeioptimizer;

import java.util.function.BooleanSupplier;
import net.minecraft.util.thread.BlockableEventLoop;
import org.slf4j.LoggerFactory;

// Start JER's own reload on the render thread. Only JER's original managed wait
// is postponed, and only for the speculative call whose return value is ignored.
public final class JerOverlap {
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("jeioptimizer");
    private static boolean attempted;
    private static Thread starting;
    private static boolean guarded;
    private static volatile Runnable pending;
    // LoggingIn runs after the client level is installed. JER needs that level.
    // Keep its managed wait on the client thread and drain it before the first read.
    public static void onLogin(io.netty.channel.Channel ch){opportunity(ch,"multiplayer login");}
    public static void onRecipes(io.netty.channel.Channel ch){opportunity(ch,"recipe update");}
    static boolean eligible(io.netty.channel.Channel ch){
        return ch!=null && ch.isActive() && ch.remoteAddress() instanceof java.net.InetSocketAddress
            && !Settings.flag("recipewire.disabled") && !Settings.flag("recipewire.noWarm")
            && !Settings.flag("recipewire.noEarlyJer") && !Settings.flag("recipewire.noJerOverlap");
    }
    private static void opportunity(io.netty.channel.Channel ch,String phase){
        if(attempted || !eligible(ch))return;
        LOG.info("JER preload opportunity at {}",phase);
        start();
    }
    static void start(){
        if(attempted || dev.jeioptimizer.Settings.flag("recipewire.noJerOverlap"))return;

        try{
            var info=net.minecraftforge.fml.ModList.get().getModContainerById("jeresources");
            if(info.isEmpty() || !info.get().getModInfo().getVersion().toString().equals("1.4.0.247"))return;
            var method=Class.forName("jeresources.util.LootTableHelper").getMethod("getLootDataManager");
            attempted=true;
            long time=System.nanoTime();
            launch(()->method.invoke(null));
            LOG.info("JER preload setup {} ms",(System.nanoTime()-time)/1000000);
        }catch(Exception | LinkageError e){LOG.warn("JER preloading unavailable",e);}
    }
    interface Launch {void run() throws Exception;}
    static void launch(Launch invoke)throws Exception{
        starting=Thread.currentThread();guarded=false;
        try{invoke.run();}finally{starting=null;guarded=false;}
    }
    public static void beforeRead(){
        if(Thread.currentThread()==starting)guarded=true;
        finish();
    }
    public static void waitFor(BlockableEventLoop<?> loop,BooleanSupplier done){
        intercept(()->loop.m_18701_(done));
    }
    static void intercept(Runnable wait){
        if(Thread.currentThread()!=starting || !guarded || pending!=null){wait.run();return;}
        long began=System.nanoTime();
        pending=()->{
            long until=System.nanoTime();
            wait.run();
            LOG.info("JER loot reload overlap window {} ms, remaining wait {} ms",
                (until-began)/1000000,(System.nanoTime()-until)/1000000);
        };
        LOG.info("JER loot reload started before JEI ingredient registration");
    }
    public static void finish(){
        var task=pending;
        if(task!=null){
            try{task.run();}finally{pending=null;}
        }
    }
}
