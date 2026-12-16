package dev.justenoughcaching;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import java.lang.reflect.*;

final class ClientTiming {
    private static Method screen;
    private static Field current,player;
    private static Object minecraft,inventory;
    static void register(){
        Benchmark.prepare();
        var bus=MinecraftForge.EVENT_BUS;
        bus.addListener(ClientTiming::opening);
        bus.addListener(ClientTiming::login);
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST,ClientTiming::recipes);
        bus.addListener(ClientTiming::world);
        bus.addListener(ClientTiming::frame);
        bus.addListener(ClientTiming::beforeRender);
        bus.addListener(ClientTiming::render);
        bus.addListener(ClientTiming::logout);
    }
    private static void opening(ScreenEvent.Opening event){
        try {
            Object next=ScreenEvent.Opening.class.getMethod("getNewScreen").invoke(event);
            if(next==null)return;
            switch(next.getClass().getName()){
                case "net.minecraft.client.gui.screens.ConnectScreen" -> {
                    inventory=null;
                    Benchmark.connect();
                }
                case "net.minecraft.client.gui.screens.inventory.InventoryScreen",
                     "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen" -> {
                    inventory=next;
                    Benchmark.open();
                }
            }
        }catch(ReflectiveOperationException e){Benchmark.error(e);}
    }
    private static void recipes(RecipesUpdatedEvent event){Benchmark.recipeEvent();}
    private static void login(ClientPlayerNetworkEvent.LoggingIn event){
        Benchmark.login();
        try {
            Class<?> type=Class.forName("net.minecraft.client.Minecraft");
            minecraft=type.getMethod("m_91087_").invoke(null);
            current=type.getField("f_91080_");
            player=type.getField("f_91074_");
            screen=ScreenEvent.class.getMethod("getScreen");
        }catch(ReflectiveOperationException e){Benchmark.error(e);}
    }
    private static void world(RenderLevelStageEvent event){
        if(event.getStage()==RenderLevelStageEvent.Stage.AFTER_LEVEL)Benchmark.world();
    }
    private static void frame(TickEvent.RenderTickEvent event){
        if(event.phase!=TickEvent.Phase.END || !Benchmark.waiting() || current==null || player==null)return;
        try {
            if(current.get(minecraft)==null && player.get(minecraft)!=null)Benchmark.play();
        }catch(ReflectiveOperationException e){Benchmark.error(e);}
    }
    private static void beforeRender(ScreenEvent.Render.Pre event){
        if(inventory==null || screen==null)return;
        try{if(screen.invoke(event)==inventory)Benchmark.beforeRender();}
        catch(ReflectiveOperationException e){Benchmark.error(e);}
    }
    private static void render(ScreenEvent.Render.Post event){
        if(inventory==null || screen==null)return;
        try{
            if(screen.invoke(event)==inventory){inventory=null;Benchmark.rendered();}
        }catch(ReflectiveOperationException e){Benchmark.error(e);}
    }
    private static void logout(ClientPlayerNetworkEvent.LoggingOut event){
        inventory=null;
        Benchmark.logout();
    }
}
