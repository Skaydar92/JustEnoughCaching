package dev.jeioptimizer;
import java.util.*;
// No linkage to optional mods outside the pseudo mixin.
public final class Scrolls {
    private final Map<Object,Map<Integer,Object>> spells=new IdentityHashMap<>();
    int hits,size;
    public Object get(Object spell,int level){
        var levels=spells.get(spell);
        var result=levels==null?null:levels.get(level);
        if(result!=null)hits++;
        return result;
    }
    public void add(Object spell,int level,Object value){
        if(size<8192 && spells.computeIfAbsent(spell,k->new HashMap<>()).put(level,value)==null)size++;
    }
    void clear(){spells.clear();size=hits=0;}
}
