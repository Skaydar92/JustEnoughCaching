package dev.recipewire;
import java.util.*;
import mezz.jei.common.search.LuceneSearchStorage;
import mezz.jei.modshade.org.apache.lucene.store.Directory;
class SearchTest {
    static Object field(Object o,String name)throws Exception{
        var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);
    }
    static void run() throws Exception{
        int[] calls={0};
        JerOverlap.intercept(()->calls[0]++);
        JerOverlap.launch(()->JerOverlap.intercept(()->calls[0]++));
        assert calls[0]==2;
        JerOverlap.launch(()->{JerOverlap.beforeRead();JerOverlap.intercept(()->calls[0]++);});
        assert calls[0]==2;
        JerOverlap.beforeRead();JerOverlap.finish();assert calls[0]==3;
        System.out.println("PASS: JER wait deferred only on guarded launch and drained once");
        var a=new LuceneSearchStorage<String>();
        var b=new LuceneSearchStorage<String>();
        for(int i=0;i<20000;i++){a.put("key"+i,"old"+i);b.put("key"+i,"new"+i);}
        List<?> keys=List.copyOf((List<?>)field(a,"pending"));
        long start=System.nanoTime();
        a.getSearchResults("key12345",v->{});
        System.out.println("Cold search ms "+(System.nanoTime()-start)/1000000);
        SearchCache.save((Directory)field(a,"directory"),keys);
        var dest=(Directory)field(b,"directory");
        List<?> current=(List<?>)field(b,"pending");
        assert !SearchCache.restore(dest,current.subList(1,current.size()));
        assert !SearchCache.equivalent(List.of(1,2,2),List.of(1,1,2));
        var shifted=new LuceneSearchStorage<String>();
        shifted.put("key1","new1");shifted.put("key0","new0");
        assert !SearchCache.equivalent(keys.subList(0,2),(List<?>)field(shifted,"pending"));
        Collections.reverse(current);
        assert SearchCache.restore(dest,current);
        current.clear();
        var dirty=b.getClass().getDeclaredField("readerDirty");dirty.setAccessible(true);dirty.set(b,true);
        var results=new ArrayList<String>();
        b.getSearchResults("key12345",results::addAll);
        assert results.equals(List.of("new12345")):results;
        System.out.println("PASS: real JEI search snapshot, changed inputs and fresh value table");
    }
}
