package dev.jeicache;
import java.util.*;
import mezz.jei.common.search.LuceneSearchStorage;
import mezz.jei.modshade.org.apache.lucene.store.Directory;
class SearchTest {
    static Object field(Object o,String name)throws Exception{
        var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);
    }
    static void run() throws Exception{
        var sha=java.security.MessageDigest.getInstance("SHA-256");
        var hasher=new SearchDisk.GroupHasher(sha);
        for(var terms:List.of(List.of("a","a","","漢字","ä"),List.of("x".repeat(4096)),
                               List.of("b"),List.of(String.valueOf((char)0xd800)))){
            var buf=new java.io.ByteArrayOutputStream();
            var out=new java.io.DataOutputStream(buf);
            out.writeInt(terms.size());
            for(String term:terms){out.writeInt(term.length());out.writeChars(term);}
            assert Arrays.equals(sha.digest(buf.toByteArray()),hasher.hash(terms));
        }
        System.out.println("PASS: reusable search buffer matches reference UTF-16 including duplicates and resizing");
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
