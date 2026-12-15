package dev.jeioptimizer;
import java.util.*;
import java.util.function.Function;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;

// A null key list means "always test". Preserve source order and duplicate recipes.
public final class Candidates<K,V>{
    private record Entry<V>(int position,V value){}
    private final Map<K,List<Entry<V>>> byKey=new IdentityHashMap<>();
    private final List<Entry<V>> unknown=new ArrayList<>();
    private int size;
    public Candidates(Collection<V> source,Function<V,List<K>> keys){
        int links=0;
        for(V value:source){
            var entry=new Entry<>(size++,value);
            var options=keys.apply(value);
            if(options==null || options.size()>512 || links+options.size()>500000){
                unknown.add(entry);continue;
            }
            for(K k:options){
                var list=byKey.computeIfAbsent(k,x->new ArrayList<>());
                if(list.isEmpty() || list.get(list.size()-1)!=entry){list.add(entry);links++;}
            }
        }
    }
    public List<V> select(K key){
        var matches=byKey.getOrDefault(key,List.of());
        var out=new ArrayList<V>(matches.size()+unknown.size());
        int j=0;
        for(var match:matches){
            while(j<unknown.size() && unknown.get(j).position<match.position)out.add(unknown.get(j++).value);
            out.add(match.value);
        }
        while(j<unknown.size())out.add(unknown.get(j++).value);
        return out;
    }
    public static List<Item> items(Recipe<?> recipe){
        try{
            var inputs=recipe.m_7527_();
            if(inputs.isEmpty())return null;
            var ingredient=inputs.get(0);
            if(ingredient.getClass()!=Ingredient.class)return null;
            var options=ingredient.m_43908_();
            if(options.length==0 || options.length>512)return null;
            var result=new ArrayList<Item>(options.length);
            for(var stack:options){
                if(stack.m_41619_())return null;
                result.add(stack.m_41720_());
            }
            return result;
        }catch(RuntimeException e){return null;}
    }
    public static boolean enabled(String flag){
        return !dev.jeioptimizer.Settings.flag("recipewire.disabled") && !dev.jeioptimizer.Settings.flag("recipewire."+flag);
    }
}
