package dev.jeicache;

import io.netty.channel.Channel;
import java.nio.file.*;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.recipe.vanilla.*;
import org.slf4j.LoggerFactory;

public final class WarmCache {
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("jeicache");
    static final long LIMIT=160L<<20;
    private static long resources;
    private static WarmCache saved;
    private static Thread renderThread;
    SessionKey key;
    private static final io.netty.util.AttributeKey<Map<String,String>> PROOFS=io.netty.util.AttributeKey.valueOf("jeicache.spoutProofs.v1");
    private static Channel publishing;
    private static void unpublish(){
        if(publishing!=null)publishing.attr(PROOFS).set(null);
        publishing=null;
    }
    private int prepared;
    void prepareAnvils(){
        if(dev.jeicache.Settings.flag("recipewire.noAnvilPrep"))return;
        long room=Math.min(32L<<20,LIMIT-used);
        for(var e:anvils.entrySet()){
            var p=e.getValue();
            long extra=(long)p.rawLength()-p.bytes().length;
            if(p.rawLength()==0 || extra<=0 || extra>room)continue;
            e.setValue(new Packed(0,p.unpack()));
            used+=extra;room-=extra;prepared++;
        }
    }
    final Map<String,String> proofs=new HashMap<>();

    private final Map<String,long[]> batches=new HashMap<>();
    public void batch(String name,int size,long ns){
        var values=batches.computeIfAbsent(name,k->new long[3]);
        values[0]+=ns;values[1]+=size;values[2]++;
    }
    final Map<CompoundTag,Packed> anvils=new HashMap<>();
    final Map<Tip,String[]> tips=new HashMap<>();
    Packed grind;
    long used;
    private int hits,tipHits;
    public static String benchmarkState="bypass";
    public static int benchmarkAnvil,benchmarkTips;
    public static void resetBenchmark(){benchmarkState="bypass";benchmarkAnvil=benchmarkTips=0;}
    private long started;
    private boolean warned;
    boolean fromDisk,queued;
    boolean searchRam;
    final Map<String,Map<String,byte[]>> search=new LinkedHashMap<>();
    String diskKey;
    Map<String,String> fields;
    WarmCache(SessionKey k){key=k;}
    public record Tip(CompoundTag data,List<String> names,List<String> mods,boolean advanced){}
    public final SupplierCache suppliers=new SupplierCache();
    public static void begin(Channel ch,RegistryAccess access,net.minecraft.world.item.crafting.RecipeManager recipes){
        unpublish();
        String digest=SessionKey.consume(ch);
        if(digest==null || access==null || !ch.isActive() || ch.remoteAddress()==null || SessionKey.endpoint(ch)==null ||
            dev.jeicache.Settings.flag("recipewire.noWarm") || dev.jeicache.Settings.flag("recipewire.disabled")){
            LOG.info("JEI warm cache bypassed, using normal startup");
            saved=null;renderThread=null;return;
        }
        try {
            long t=System.nanoTime();
            var k=new SessionKey(SessionKey.endpoint(ch),digest,Fingerprint.registries(access),
                Fingerprint.config(Path.of("config")),resources);
            boolean same=saved!=null && saved.key.equals(k);
            if(!same){
                if(saved!=null)LOG.info("Cache change: endpoint={} recipes={} registry/tags={} config={}",
                    !saved.key.endpoint().equals(k.endpoint()),!saved.key.recipes().equals(k.recipes()),
                    !saved.key.registries().equals(k.registries()),!saved.key.config().equals(k.config()));
                if(saved!=null)for(String change:Fingerprint.differences(saved.key.config(),k.config()))
                    LOG.info("JEI config change {}",change);
                saved=DiskCache.loadOnce(k);
            }
            saved.suppliers.open(recipes);
            benchmarkState=same?"ram":saved.fromDisk?"disk":"cold";
            publishing=ch;ch.attr(PROOFS).set(saved.proofs);
            renderThread=Thread.currentThread();
            saved.batches.clear();saved.started=t;saved.hits=0;saved.tipHits=0;
            LOG.info("JEI snapshot {} validation {} ms",same?"MATCH":saved.fromDisk?"DISK HIT":"COLD",(System.nanoTime()-t)/1000000);

        } catch(Exception e){saved=null;renderThread=null;LOG.warn("JEI validation unavailable, rebuilding",e);}
    }
    public static void finish(){
        var c=active();
        if(c==null)return;
        unpublish();
        c.suppliers.close();
        long gtNs=0,gtCount=0;
        for(var batch:c.batches.entrySet()){
            if(batch.getKey().startsWith("gtceu:")){
                gtNs+=batch.getValue()[0];
                gtCount+=batch.getValue()[1];
            }
        }
        if(gtCount>0)LOG.info("GTCEu JEI batches {} ms for {} recipes",gtNs/1000000,gtCount);
        LOG.info("Vanilla anvil records pre-inflated {}",c.prepared);
        c.batches.entrySet().stream().sorted((a,b)->Long.compare(b.getValue()[0],a.getValue()[0])).limit(10).forEach(e->{
            var v=e.getValue();
            LOG.info("JEI batch {} {} ms for {} recipes across {} calls",e.getKey(),v[0]/1000000,v[1],v[2]);
        });
        c.batches.clear();
        benchmarkAnvil=c.hits;benchmarkTips=c.tipHits;
        DiskCache.save(c);
        c.searchRam=true;
        LOG.info("JEI ready in {} ms, anvil inputs reused {}/{}, tooltip hits {}/{}, estimated {} MiB",
            (System.nanoTime()-c.started)/1000000,c.hits,c.anvils.size(),c.tipHits,c.tips.size(),c.used>>20);
        renderThread=null;
    }
    public static void abort(){unpublish();if(renderThread!=null)saved=null;renderThread=null;}
    public static void invalidate(){unpublish();resources++;saved=null;renderThread=null;}
    public static WarmCache active(){return Thread.currentThread()==renderThread?saved:null;}
    private void warn(RuntimeException e){
        if(!warned){LOG.warn("Skipping an incompatible cached entry",e);warned=true;}
    }
    private static CompoundTag stack(ItemStack s){
        if(s.m_41619_() || s.m_41613_()>127)return null;
        CompoundTag tag=s.m_41739_(new CompoundTag());
        return tag.m_263179_()>16384?null:tag;
    }
    public Stream<IJeiAnvilRecipe> anvil(ItemStack item,Supplier<Stream<IJeiAnvilRecipe>> normal){
        CompoundTag k;
        try{k=stack(item);}catch(RuntimeException e){warn(e);return normal.get();}
        if(k==null)return normal.get();
        Packed record=anvils.get(k);
        if(record!=null){
            try{
                var out=Rows.decode(record.unpack(),IJeiAnvilRecipe.class);hits++;return out.stream();
            }catch(RuntimeException e){used-=128L+k.m_263179_()+record.cost();anvils.remove(k);warn(e);}
        }
        if(used>=LIMIT)return normal.get();
        var rows=normal.get().toList();
        try{
            Packed data=Packed.of(Rows.encode(rows,false));
            long cost=128L+k.m_263179_()+data.cost();
            if(used+cost<=LIMIT){anvils.put(k.m_6426_(),data);used+=cost;}
        }catch(RuntimeException e){warn(e);}
        return rows.stream();
    }
    public Stream<IJeiGrindstoneRecipe> grind(Supplier<Stream<IJeiGrindstoneRecipe>> normal){
        if(grind!=null){
            try{
                var out=Rows.decode(grind.unpack(),IJeiGrindstoneRecipe.class);
                LOG.info("Disenchantment HIT {} rows",out.size());return out.stream();
            }catch(RuntimeException e){used-=grind.cost();grind=null;warn(e);}
        }
        var rows=normal.get().toList();
        try{
            Packed data=Packed.of(Rows.encode(rows,true));
            if(used+data.cost()<=LIMIT){grind=data;used+=data.cost();LOG.info("Stored {} disenchantment rows",rows.size());}
        }catch(RuntimeException e){warn(e);}
        return rows.stream();
    }
    public Tip tip(Object item,List<String> names,List<String> mods,boolean advanced){
        if(!(item instanceof ItemStack s) || dev.jeicache.Settings.flag("recipewire.noTips"))return null;
        try{
            CompoundTag tag=stack(s);
            if(tag!=null)return new Tip(tag,List.copyOf(names),List.copyOf(mods),advanced);
        }catch(RuntimeException e){warn(e);}
        return null;
    }
    public Set<String> lookup(Tip k){
        String[] data=tips.get(k);
        if(data==null)return null;
        tipHits++;return new LinkedHashSet<>(Arrays.asList(data));
    }
    public void remember(Tip k,Set<String> text){
        if(text==null || used>=LIMIT || tips.containsKey(k))return;
        long cost=384L+k.data.m_263179_();
        for(String s:text)cost+=64L+s.length()*2L;
        if(used+cost>LIMIT)return;
        tips.put(new Tip(k.data.m_6426_(),k.names,k.mods,k.advanced),text.toArray(String[]::new));used+=cost;
    }
}
