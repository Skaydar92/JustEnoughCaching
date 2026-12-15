package dev.jeioptimizer;
import java.util.*;
import io.netty.channel.Channel;
import io.netty.util.AttributeKey;

public final class OptimizerSession {
    private static final ThreadLocal<OptimizerSession> ACTIVE=new ThreadLocal<>();
    private static final AttributeKey<Map<String,String>> PROOFS=AttributeKey.valueOf("jeicache.spoutProofs.v1");
    private final Channel channel;
    FluidPlan fluids;
    public final Scrolls scrolls=new Scrolls();
    public boolean arcaneEnabled;
    final Map<String,String> proofs=new HashMap<>();
    final Set<String> blocked=new HashSet<>();
    OptimizerSession(Channel channel){this.channel=channel;}
    Map<String,String> references(){
        var shared=channel==null?null:channel.attr(PROOFS).get();
        return shared==null?proofs:shared;
    }
    public static OptimizerSession active(){return ACTIVE.get();}
    public static void begin(Channel ch){
        if(ch==null || !ch.isActive() || dev.jeioptimizer.Settings.flag("recipewire.disabled"))return;
        var saved=new OptimizerSession(ch);
            saved.arcaneEnabled=!dev.jeioptimizer.Settings.flag("recipewire.noArcane") &&
                net.minecraftforge.fml.ModList.get().getModContainerById("irons_spellbooks")
                .map(m->Set.of("3.16.4","1.20.1-3.16.4").contains(m.getModInfo().getVersion().toString())).orElse(false);
        ACTIVE.set(saved);
        if(ch.remoteAddress() instanceof java.net.InetSocketAddress)JerOverlap.start();
    }
    public static void finish(){
        var session=active();
        if(session==null)return;
        ACTIVE.remove();
        JerOverlap.finish();
        org.slf4j.LoggerFactory.getLogger("jeioptimizer").info("Arcane anvil reused {} scroll containers, {} distinct. Create pruned {} candidates",session.scrolls.hits,session.scrolls.size,session.skipped);
    }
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
}
