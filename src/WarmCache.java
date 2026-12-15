package dev.recipewire;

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
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("recipewire");
    static final long LIMIT=160L<<20;
    private static long resources;
    private static WarmCache saved;
    private static Thread renderThread;
    SessionKey key;
    FluidPlan fluids;
    public final Scrolls scrolls=new Scrolls();
    public boolean arcaneEnabled;
    private int prepared;
    void prepareAnvils(){
        if(Boolean.getBoolean("recipewire.noAnvilPrep"))return;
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
    final Set<String> blocked=new HashSet<>();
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
    private long started;
    private boolean warned;
    boolean fromDisk,queued;
    boolean searchRam;
    final Map<String,Map<String,byte[]>> search=new LinkedHashMap<>();
    String diskKey;
    Map<String,String> fields;
    WarmCache(SessionKey k){key=k;}
    public record Tip(CompoundTag data,List<String> names,List<String> mods,boolean advanced){}
    private final Map<List<net.minecraft.world.item.crafting.Recipe<?>>, Candidates<net.minecraft.world.item.Item,net.minecraft.world.item.crafting.Recipe<?>>> create=new IdentityHashMap<>();
    private long skipped;
    public static Iterator<net.minecraft.world.item.crafting.Recipe<?>> createCandidates(List<net.minecraft.world.item.crafting.Recipe<?>> source,net.minecraft.world.item.crafting.Recipe<?> query){
        var c=active();
        if(c==null || source.size()<32 || !Candidates.enabled("noCreate"))return source.iterator();
        try{
            var inputs=query.m_7527_();
            if(inputs.isEmpty())return source.iterator();
            var choices=inputs.get(0).m_43908_();
            if(choices.length==0 || choices[0].m_41619_())return source.iterator();
            var index=c.create.computeIfAbsent(source,list->new Candidates<>(list,Candidates::items));
            var result=index.select(choices[0].m_41720_());
            c.skipped+=source.size()-result.size();return result.iterator();
        }catch(RuntimeException ignored){return source.iterator();}
    }
    public final SupplierCache suppliers=new SupplierCache();
    public static void begin(Channel ch,RegistryAccess access,net.minecraft.world.item.crafting.RecipeManager recipes){
        String digest=SessionKey.consume(ch);
        if(digest==null || access==null || !ch.isActive() || ch.remoteAddress()==null || SessionKey.endpoint(ch)==null ||
            Boolean.getBoolean("recipewire.noWarm") || Boolean.getBoolean("recipewire.disabled")){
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
            saved.scrolls.clear();
            saved.arcaneEnabled=!Boolean.getBoolean("recipewire.noArcane") &&
                net.minecraftforge.fml.ModList.get().getModContainerById("irons_spellbooks")
                .map(m->Set.of("3.16.4","1.20.1-3.16.4").contains(m.getModInfo().getVersion().toString())).orElse(false);
            renderThread=Thread.currentThread();
            saved.batches.clear();saved.started=t;saved.hits=0;saved.tipHits=0;
            LOG.info("JEI snapshot {} validation {} ms",same?"MATCH":saved.fromDisk?"DISK HIT":"COLD",(System.nanoTime()-t)/1000000);
            if(ch.remoteAddress() instanceof java.net.InetSocketAddress)JerOverlap.start();
        } catch(Exception e){saved=null;renderThread=null;LOG.warn("JEI validation unavailable, rebuilding",e);}
    }
    public static void finish(){
        var c=active();
        if(c==null)return;
        JerOverlap.finish();
        c.suppliers.close();
        LOG.info("Arcane anvil reused {} scroll containers, {} distinct, {} vanilla anvil records pre-inflated",c.scrolls.hits,c.scrolls.size,c.prepared);
        c.scrolls.clear();c.arcaneEnabled=false;
        c.batches.entrySet().stream().sorted((a,b)->Long.compare(b.getValue()[0],a.getValue()[0])).limit(10).forEach(e->{
            var v=e.getValue();
            LOG.info("JEI batch {} {} ms for {} recipes across {} calls",e.getKey(),v[0]/1000000,v[1],v[2]);
        });
        c.batches.clear();
        LOG.info("Create indexed {} exclusion lists, pruned {} candidates",c.create.size(),c.skipped);
        c.create.clear();c.skipped=0;
        DiskCache.save(c);
        c.fluids=null;c.searchRam=true;
        LOG.info("JEI ready in {} ms, anvil inputs reused {}/{}, tooltip hits {}/{}, estimated {} MiB",
            (System.nanoTime()-c.started)/1000000,c.hits,c.anvils.size(),c.tipHits,c.tips.size(),c.used>>20);
        renderThread=null;
    }
    public static void abort(){JerOverlap.finish();if(renderThread!=null)saved=null;renderThread=null;}
    public static void invalidate(){resources++;saved=null;renderThread=null;}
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
        if(!(item instanceof ItemStack s) || Boolean.getBoolean("recipewire.noTips"))return null;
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
