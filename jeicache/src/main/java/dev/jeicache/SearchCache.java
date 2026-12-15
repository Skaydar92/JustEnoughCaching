package dev.jeicache;

import java.util.*;
import java.io.IOException;
import mezz.jei.modshade.org.apache.lucene.store.*;
import org.slf4j.LoggerFactory;

// Entries in JEI 15.75.0.244 are immutable records of (String key, int valueId).
// Do not retain the storage instance, its value table or the world.
public final class SearchCache {
    private static final long LIMIT=64L<<20;
    private record Index(List<?> keys,Directory files,long weight){}
    private static final Deque<Index> pool=new ArrayDeque<>();
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("jeicache");
    private static void copy(Directory from, Directory to) throws IOException {
        for(String file:from.listAll()) to.copyFrom(from,file,file,IOContext.DEFAULT);
    }
    // Only the order of documents can change. IDs, keys and duplicate counts must match.
    static boolean equivalent(List<?> a,List<?> b){
        if(a.size()!=b.size())return false;
        if(a.equals(b))return true;
        Map<Object,Integer> counts=new HashMap<>();
        for(Object key:a) counts.merge(key,1,Integer::sum);
        for(Object key:b){
            Integer n=counts.get(key);
            if(n==null)return false;
            if(n==1)counts.remove(key);else counts.put(key,n-1);
        }
        return counts.isEmpty();
    }
    public static synchronized boolean restore(Directory target,List<?> keys){
        return restore(target,keys,null,null);
    }
    public static synchronized boolean restore(Directory target,List<?> keys,List<Object> values,Map<Object,Integer> ids){
        long start=System.nanoTime();
        for(Index index:pool){
            if(!equivalent(index.keys,keys)) continue;
            try {
                if(target.listAll().length!=0)return false;
                copy(index.files,target);
                LOG.info("JEI search HIT {} entries in {} ms",keys.size(),(System.nanoTime()-start)/1000000);
                return true;
            } catch(IOException | RuntimeException e){
                LOG.warn("JEI search restore failed, rebuilding",e);
                try { for(String f:target.listAll())target.deleteFile(f); } catch(IOException ignored){}
                return false;
            }
        }
        var c=WarmCache.active();
        if(c!=null && (c.fromDisk || c.searchRam) && !dev.jeicache.Settings.flag("recipewire.noDiskSearch")){
            try{
                if(SearchDisk.restore(c,target,keys,values,ids)){
                    // Incoming entries use the pre-remap IDs and cannot label this RAM index.
                    LOG.info("JEI search {} HIT {} entries in {} ms",c.searchRam?"RAM":"DISK",keys.size(),(System.nanoTime()-start)/1000000);
                    return true;
                }
            }catch(Exception e){LOG.warn("Skipping disk search restore",e);}
        }
        LOG.info("JEI search MISS {} entries, {} snapshots",keys.size(),pool.size()+(c==null?0:c.search.size()));
        return false;
    }
    public static synchronized void save(Directory source,List<?> keys){
        if(keys.isEmpty() || !keys.get(0).getClass().getName().equals("mezz.jei.common.search.LuceneSearchStorage$Entry"))return;
        try {
            var c=WarmCache.active();
            if(c!=null && c.diskKey!=null && !dev.jeicache.Settings.flag("recipewire.noDiskSearch")){
                try{
                    SearchDisk.capture(c,source,keys);
                    return;
                }catch(Exception e){LOG.warn("Skipping grouped search capture",e);}
            }
            long cost=keys.size()*128L;
            for(String file:source.listAll()) cost+=source.fileLength(file);
            if(cost>LIMIT || source.listAll().length==0)return;
            long used=pool.stream().mapToLong(Index::weight).sum();
            while(used+cost>LIMIT || pool.size()>=24){
                Index old=pool.removeFirst(); used-=old.weight; old.files.close();
            }
            Directory snapshot=new ByteBuffersDirectory();
            copy(source,snapshot);
            pool.addLast(new Index(List.copyOf(keys),snapshot,cost));
            LOG.info("JEI search stored {} entries",keys.size());
        } catch(IOException | RuntimeException e){LOG.warn("Skipping search snapshot",e);}
    }
}
