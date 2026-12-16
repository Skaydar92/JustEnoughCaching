package dev.justenoughcaching;

import dev.jeioptimizer.Settings;
import java.util.IdentityHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

// Per-shape, read-only reuse while GT counts preview parts. Never retain the dummy world.
public final class PatternDrops {
    private static final ClassValue<Boolean> DEFAULT_PICK=new ClassValue<>(){
        protected Boolean computeValue(Class<?> type){
            try{
                return type.getMethod("m_7397_",BlockGetter.class,BlockPos.class,BlockState.class)
                    .getDeclaringClass()==Block.class;
            }catch(ReflectiveOperationException | LinkageError | SecurityException e){return false;}
        }
    };
    private final IdentityHashMap<BlockState,ItemStack> values=new IdentityHashMap<>();
    private int hits,calls;
    public static PatternDrops open(){
        return "baseline".equals(System.getProperty("jec.benchmark")) || Settings.flag("recipewire.disabled")
            || Settings.flag("recipewire.noPatternDrops") ? null : new PatternDrops();
    }
    public ItemStack pick(Block block,BlockGetter world,BlockPos pos,BlockState state){
        calls++;
        ItemStack cached=values.get(state);
        if(cached!=null){hits++;return cached;}
        ItemStack stack=block.m_7397_(world,pos,state);
        if(!stack.m_41619_() && !stack.m_41782_() && stack.m_41613_()==1 && DEFAULT_PICK.get(block.getClass()))
            values.put(state,stack);
        return stack;
    }
    public void finish(){Benchmark.patternCounts(calls,hits);}
}
