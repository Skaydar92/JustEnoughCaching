package dev.jeioptimizer;

import java.util.*;
import java.util.function.*;
import java.security.*;
import io.netty.buffer.Unpooled;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.crafting.*;
import org.slf4j.LoggerFactory;

// Only the outer call publishes recipes. The two inner enumerations use private
// collectors, so verification never registers duplicate recipes with JEI.
public final class FluidAudit {
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("jeioptimizer");
    private static final ThreadLocal<Boolean> inside=new ThreadLocal<>();
    static String signature(List<String> rows)throws NoSuchAlgorithmException{
        var md=MessageDigest.getInstance("SHA-256");
        rows.sort(null);
        for(String row:rows)md.update(HexFormat.of().parseHex(row));
        return HexFormat.of().formatHex(md.digest());
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    static String digest(List<Recipe<?>> recipes)throws Exception{
        var md=MessageDigest.getInstance("SHA-256");
        var rows=new ArrayList<String>(recipes.size());
        var buf=new FriendlyByteBuf(Unpooled.buffer(512,4<<20));
        try{
            for(var recipe:recipes){
                buf.clear();
                RecipeSerializer serializer=recipe.m_7707_();
                for(String s:List.of(recipe.getClass().getName(),recipe.m_6423_().toString(),serializer.getClass().getName())){
                    byte[] data=s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    buf.writeInt(data.length);buf.writeBytes(data);
                }
                serializer.m_6178_(buf,recipe);
                md.update(buf.nioBuffer(0,buf.writerIndex()));
                rows.add(HexFormat.of().formatHex(md.digest()));
            }
            return signature(rows);
        }finally{buf.release();}
    }
    static boolean compare(OptimizerSession c,String category,String expected,String actual,int references,int candidates){
        if(expected.equals(actual) && references==candidates){
            c.references().put(category,expected);return true;
        }
        c.references().remove(category);c.blocked.add(category);return false;
    }
    public static boolean run(String category,Consumer<Recipe<?>> out,IIngredientManager manager,
            BiConsumer<Consumer<Recipe<?>>,IIngredientManager> enumerate){
        var c=OptimizerSession.active();
        if(c==null || inside.get()!=null || c.blocked.contains(category) || !FluidPlan.enabled())return false;
        inside.set(true);
        var fast=new ArrayList<Recipe<?>>();
        List<Recipe<?>> chosen;
        try{
            String signature;
            long started=System.nanoTime();
            var refs=c.references();
            boolean verify=Settings.flag("recipewire.verifyFluids");
            var indices=Settings.flag("recipewire.noSpoutIndices")?null:
                new SpoutIndices(!verify && refs.containsKey(category)?refs.get(SpoutIndices.KEY):null,fast::size);
            try{
                FluidPlan.begin();
                c.fluids.indices=indices;
                try{enumerate.accept(fast::add,manager);}finally{FluidPlan.end(category);}
                signature=digest(fast);
                if(indices!=null)LOG.info("Spout index matched {} containers, skipped {} candidate pairs",indices.hits,indices.skipped);
            }catch(Exception | LinkageError failure){
                refs.remove(SpoutIndices.KEY);c.blocked.add(category);c.references().remove(category);
                LOG.warn("Create {} audit unavailable, using original generator",category,failure);
                return false;
            }
            if(signature.equals(c.references().get(category)) && !dev.jeioptimizer.Settings.flag("recipewire.verifyFluids")){
                LOG.info("Create {} verified against cached reference, {} recipes in {} ms",category,fast.size(),(System.nanoTime()-started)/1000000);
                chosen=fast;
            }else{
                refs.remove(SpoutIndices.KEY);
                var original=new ArrayList<Recipe<?>>();
                long check=System.nanoTime();
                enumerate.accept(original::add,manager);
                chosen=original;
                try{
                    String expected=digest(original);
                    if(compare(c,category,expected,signature,original.size(),fast.size())){
                        if(indices!=null)refs.put(SpoutIndices.KEY,indices.save());
                        LOG.info("Create {} audit PASS, {} recipes, original reference took {} ms",category,original.size(),(System.nanoTime()-check)/1000000);
                    }else{
                        LOG.warn("Create {} audit MISMATCH original {} optimized {}, using original",category,original.size(),fast.size());
                    }
                }catch(Exception | LinkageError failure){
                    c.references().remove(category);c.blocked.add(category);
                    LOG.warn("Create {} reference unavailable, using original",category,failure);
                }
            }
        }finally{inside.remove();c.fluids=null;}
        chosen.forEach(out);
        return true;
    }
}
