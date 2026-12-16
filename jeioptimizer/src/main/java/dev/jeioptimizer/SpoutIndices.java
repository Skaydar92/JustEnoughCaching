package dev.jeioptimizer;

import java.util.*;
import java.util.function.IntSupplier;
import java.security.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import io.netty.buffer.Unpooled;

// Only candidate positions survive between runs. Create still constructs all
// recipes. The caller verifies the complete output before publishing any rows.
final class SpoutIndices {
    static final String KEY="spoutIndices";
    private final Map<String,BitSet> positions=new LinkedHashMap<>();
    private final Set<String> loaded=new HashSet<>();
    private final IntSupplier produced;
    private Collection<FluidStack> source;
    private byte[] fingerprint;
    int hits;
    long skipped;
    SpoutIndices(String saved,IntSupplier produced){
        this.produced=produced;
        if(saved==null || saved.isEmpty())return;
        try{
            for(String line:saved.split(";")){
                if(line.length()<65 || line.charAt(64)!=':')throw new IllegalArgumentException();
                positions.put(line.substring(0,64),BitSet.valueOf(Base64.getDecoder().decode(line.substring(65))));
            }
            loaded.addAll(positions.keySet());
        }catch(IllegalArgumentException ex){positions.clear();}
    }
    String save(){
        var out=new StringBuilder();
        for(var e:positions.entrySet()){
            String value=Base64.getEncoder().encodeToString(e.getValue().toByteArray());
            if(out.length()+value.length()+66>64000)break;
            out.append(e.getKey()).append(':').append(value).append(';');
        }
        return out.toString();
    }
    private static MessageDigest sha(){
        try{return MessageDigest.getInstance("SHA-256");}
        catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    Iterator<FluidStack> select(ItemStack stack,String handler,Collection<FluidStack> fluids){
        if(stack==null || handler==null || fluids.size()<32 || fluids.size()>8192)return fluids.iterator();
        var buf=new FriendlyByteBuf(Unpooled.buffer(256,1<<20));
        try{
            var md=sha();
            if(source!=fluids){
                for(var fluid:fluids){
                    if(fluid.getClass()!=FluidStack.class)return fluids.iterator();
                    buf.clear();
                    buf.m_130079_(fluid.writeToNBT(new CompoundTag()));
                    md.update(buf.nioBuffer());
                }
                fingerprint=md.digest();source=fluids;
            }
            md.update(fingerprint);
            buf.clear();
            buf.m_130079_(stack.m_41739_(new CompoundTag()));
            md.update(buf.nioBuffer());
            md.update(handler.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return filter(HexFormat.of().formatHex(md.digest()),fluids);
        }catch(RuntimeException ex){return fluids.iterator();}
        finally{buf.release();}
    }
    <T> Iterator<T> filter(String key,Collection<T> values){
        BitSet known=positions.get(key);
        if(loaded.contains(key) && known!=null && known.length()<=values.size()){
            hits++;skipped+=values.size()-known.cardinality();
            if(known.isEmpty())return Collections.emptyIterator();
            var selected=new ArrayList<T>(known.cardinality());
            int i=0;
            for(var value:values)if(known.get(i++))selected.add(value);
            return selected.iterator();
        }
        var iter=values.iterator();
        if(positions.size()>=900)return iter;
        return new Iterator<>(){
            final BitSet success=new BitSet();
            int index=-1,before;
            private void observe(){if(index>=0 && produced.getAsInt()>before)success.set(index);}
            public boolean hasNext(){
                observe();
                boolean more=iter.hasNext();
                if(!more)positions.put(key,success);
                return more;
            }
            public T next(){observe();index++;before=produced.getAsInt();return iter.next();}
        };
    }
}
