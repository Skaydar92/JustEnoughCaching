package dev.jeioptimizer;

import java.util.*;
import java.util.function.*;

// A view passed to one WCWT preview scan. No terminal or inventory state is retained.
public final class PreviewIndex<S,K,I> extends AbstractList<S> {
    private final List<S> source;
    private final Set<K> keys=new HashSet<>();
    private final Set<I> items=Collections.newSetFromMap(new IdentityHashMap<>());
    private Boolean exact;
    private static boolean reported;
    private boolean failed;

    public PreviewIndex(List<S> source){this.source=source;}
    public int size(){return source.size();}
    public S get(int index){return source.get(index);}
    public boolean ready(){return exact!=null;}
    public boolean prepare(Function<S,K> keyOf,Function<S,I> itemOf,Predicate<List<S>> strict){
        if(failed)return false;
        if(ready())return true;
        try{
            for(S stack:source){
                if(stack==null){failed=true;return false;}
                K key=keyOf.apply(stack);
                if(key!=null)keys.add(key);
                I item=itemOf.apply(stack);
                if(item!=null)items.add(item);
            }
            exact=strict.test(source);
            if(!reported){
                reported=true;
                org.slf4j.LoggerFactory.getLogger("jeioptimizer").info("WCWT preview index active");
            }
            return true;
        }catch(RuntimeException e){
            failed=true;
            return false;
        }
    }
    public boolean containsKey(K key){return keys.contains(key);}
    public boolean exactOnly(){return exact;}
    public boolean containsItem(I item){return items.contains(item);}
}
