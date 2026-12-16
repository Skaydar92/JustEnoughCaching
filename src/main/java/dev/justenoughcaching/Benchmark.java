package dev.justenoughcaching;

import dev.jeicache.WarmCache;
import java.lang.management.ManagementFactory;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.slf4j.LoggerFactory;

public final class Benchmark {
    private static final String MODE=System.getProperty("jec.benchmark","off");
    private static final String SESSION=UUID.randomUUID().toString();
    private static final ExecutorService IO=Executors.newSingleThreadExecutor(r->{
        Thread t=new Thread(r,"JEC benchmark export"); t.setDaemon(true); return t;
    });
    private static volatile Run run;
    static void prepare(){gcTime();WarmCache.resetBenchmark();}
    private static int sequence;
    private static class Run {
        final String id=SESSION+"-"+(++sequence);
        final Thread owner=Thread.currentThread();
        final long start=System.nanoTime(),heap=used(),gc=gcTime();
        long packetStart,packetEnd,jeiStart,jeiEnd;
        int packets,jeiCalls;
        long recipeEvent,dropCalls,dropHits;
        long login,world,play,opening,pre,inventory,after,gcAfter;
        final Map<String,Long> starts=new HashMap<>(),times=new HashMap<>(),plugins=new TreeMap<>();
    }
    static void error(Exception e){LoggerFactory.getLogger("jec").warn("Benchmark unavailable",e);}
    private static long used(){Runtime r=Runtime.getRuntime();return r.totalMemory()-r.freeMemory();}
    private static long gcTime(){
        long sum=0;
        for(var bean:ManagementFactory.getGarbageCollectorMXBeans())sum+=Math.max(0,bean.getCollectionTime());
        return sum;
    }
    static void connect(){
        run=new Run();
        WarmCache.resetBenchmark();
    }
    static void login(){if(run!=null && run.login==0)run.login=System.nanoTime();}
    static boolean waiting(){return run!=null && run.login!=0 && run.play==0;}
    static void world(){
        if(waiting() && run.world==0)run.world=System.nanoTime();
    }
    static void play(){
        if(!waiting())return;
        run.play=System.nanoTime();run.after=used();run.gcAfter=gcTime();
        export();
    }
    static void open(){if(run!=null && run.play!=0 && run.inventory==0){run.opening=System.nanoTime();run.pre=0;}}
    static void beforeRender(){if(run!=null && run.opening!=0 && run.inventory==0)run.pre=System.nanoTime();}
    static void rendered(){
        if(run==null || run.opening==0 || run.inventory!=0)return;
        run.inventory=System.nanoTime()-run.opening;
        export();
    }
    static void logout(){run=null;}
    private static boolean active(){Run current=run;return current!=null && current.owner==Thread.currentThread() && current.play==0;}
    public static void begin(String key){
        if(!active())return;
        long now=System.nanoTime();
        if(key.equals("packet")){run.packets++;run.packetStart=now;}
        if(key.equals("jei")){run.jeiCalls++;run.jeiStart=now;}
        run.starts.put(key,now);
    }
    public static void end(String key){
        if(!active())return;
        Long start=run.starts.remove(key);
        if(start==null)return;
        long now=System.nanoTime();
        if(key.equals("packet"))run.packetEnd=now;
        if(key.equals("jei"))run.jeiEnd=now;
        run.times.merge(key,now-start,Long::sum);
    }
    static void recipeEvent(){
        if(active() && run.starts.containsKey("packet") && run.recipeEvent==0)run.recipeEvent=System.nanoTime();
    }
    static void patternCounts(int calls,int hits){
        if(active()){run.dropCalls+=calls;run.dropHits+=hits;}
    }
    public static void plugin(String name,long elapsed){
        if(active())run.plugins.merge(name,elapsed,Long::sum);
    }
    private static Double ms(long nanos){return nanos==0?null:nanos/1e6;}
    private static void export(){
        var r=run;
        var data=new LinkedHashMap<String,Object>();
        data.put("id",r.id);data.put("mode",MODE);
        data.put("network",label("network","LAN"));data.put("machine",label("machine","unknown"));
        data.put("join_number",sequence);data.put("java",System.getProperty("java.version"));
        data.put("max_heap_bytes",Runtime.getRuntime().maxMemory());
        data.put("cache",MODE.equals("baseline")?"disabled":WarmCache.benchmarkState);
        data.put("jec_version","0.25.0-alpha.1");
        data.put("world_render_ms",r.world==0?null:ms(r.world-r.start));
        data.put("render_to_screen_clear_ms",r.world==0?null:ms(r.play-r.world));
        data.put("join_ms",ms(r.play-r.start));data.put("connect_to_login_ms",ms(r.login-r.start));
        data.put("login_to_frame_ms",ms(r.play-r.login));data.put("inventory_ms",ms(r.inventory));
        boolean split=r.inventory!=0 && r.pre!=0;
        data.put("inventory_before_render_ms",split?ms(r.pre-r.opening):null);
        data.put("inventory_render_ms",split?ms(r.inventory-(r.pre-r.opening)):null);
        // Only split a complete, unambiguous packet interval. JEI may run separately.
        boolean packet=r.packets==1 && r.login<=r.packetStart && r.packetStart<=r.packetEnd && r.packetEnd<=r.play;
        boolean nested=packet && r.jeiCalls==1 && r.packetStart<=r.jeiStart && r.jeiStart<=r.jeiEnd && r.jeiEnd<=r.packetEnd;
        boolean event=nested && r.packetStart<=r.recipeEvent && r.recipeEvent<=r.jeiStart;
        data.put("packet_to_event_ms",event?(r.recipeEvent-r.packetStart)/1e6:null);
        data.put("event_to_jei_ms",event?(r.jeiStart-r.recipeEvent)/1e6:null);
        data.put("gt_drop_calls",r.dropCalls==0?null:r.dropCalls);
        data.put("gt_drop_hits",r.dropCalls==0?null:r.dropHits);
        data.put("packet_calls",r.packets);
        data.put("jei_calls",r.jeiCalls);
        data.put("login_to_packet_ms",packet?(r.packetStart-r.login)/1e6:null);
        data.put("packet_to_frame_ms",packet?(r.play-r.packetEnd)/1e6:null);
        data.put("packet_before_jei_ms",nested?(r.jeiStart-r.packetStart)/1e6:null);
        data.put("packet_after_jei_ms",nested?(r.packetEnd-r.jeiEnd)/1e6:null);
        for(String key:List.of("packet","jei","search","gt_multiblock","gt_shapes","gt_drops","gt_machine","gt_processing","gt_veins","gt_bedrock_fluid","gt_bedrock_ore"))data.put(key+"_ms",ms(r.times.getOrDefault(key,0L)));
        data.put("heap_before_bytes",r.heap);data.put("heap_after_bytes",r.after);
        data.put("gc_ms",r.gcAfter-r.gc);data.put("anvil_hits",WarmCache.benchmarkAnvil);
        data.put("tooltip_hits",WarmCache.benchmarkTips);
        var plugins=new TreeMap<String,Double>();
        r.plugins.forEach((key,value)->plugins.put(key,ms(value)));
        IO.execute(()->{
            try{write(Path.of("jec-benchmarks"),r.id,data,plugins);}
            catch(Exception e){error(e);}
        });
    }
    private static String label(String key,String fallback){
        String value=System.getProperty("jec."+key,fallback);
        return value.matches("[a-zA-Z0-9][a-zA-Z0-9_.-]{0,48}")?value:fallback;
    }
    static void write(Path dir,String id,Map<String,Object> data,Map<String,Double> plugins)throws Exception{
        Files.createDirectories(dir);
        Path cache=Path.of("recipewire-cache");
        long size=0;
        if(Files.isDirectory(cache))try(var paths=Files.list(cache)){
            for(Path file:paths.filter(Files::isRegularFile).toList()){
                try{size+=Files.size(file);}catch(java.io.IOException ignored){}
            }
        }
        data.put("cache_bytes_at_export",size);
        var csv=new StringJoiner(",");
        for(Object value:data.values())csv.add(Objects.toString(value,""));
        save(dir,id+".csv",String.join(",",data.keySet())+"\n"+csv+"\n");
        data.put("recipe_plugins_ms",plugins);
        save(dir,id+".json",new com.google.gson.GsonBuilder().serializeNulls().setPrettyPrinting().create().toJson(data));
        LoggerFactory.getLogger("jec").info("Benchmark {} {} join {} ms, inventory {} ms, cache {}",
            id,MODE,data.get("join_ms"),data.get("inventory_ms"),data.get("cache"));
    }
    private static void save(Path dir,String file,String value)throws Exception{
        Path tmp=dir.resolve(file+".tmp");
        Files.writeString(tmp,value);
        Files.move(tmp,dir.resolve(file),StandardCopyOption.REPLACE_EXISTING);
    }
}
