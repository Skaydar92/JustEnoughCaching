package dev.jeicache;
import java.nio.file.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
public class Restart {
    public static void main(String[] args)throws Exception{
        Path root=Path.of("build","restart");
        Files.createDirectories(root);
        Path file=root.resolve("cache.bin");
        var key=new SessionKey("host","recipes","tags",Map.of("cfg","1"),1);
        String hash=DiskCache.key(key,"mods",root);
        var t=new CompoundTag();t.m_128359_("id","minecraft:book");
        var tip=new WarmCache.Tip(t,List.of("Book"),List.of("Minecraft"),true);
        var id=new ResourceLocation("gtceu","example");
        var row=new SupplierCache.Key(id,id,"Recipe","Handler",1);
        var storage=new mezz.jei.common.search.LuceneSearchStorage<String>();
        for(int k=0;k<20000;k++){
            int i=args[0].equals("write")?k:19999-k;
            String value=args[0]+i;
            storage.put("key"+i,value);
            if(i%2==0)storage.put("even",value);
        }
        var values=(List<Object>)SearchTest.field(storage,"values");
        var ids=(Map<Object,Integer>)SearchTest.field(storage,"valueIds");
        var directory=(mezz.jei.modshade.org.apache.lucene.store.Directory)SearchTest.field(storage,"directory");
        var entries=(List<?>)SearchTest.field(storage,"pending");
        if(args[0].equals("write")){
            var c=new WarmCache(key);c.diskKey=hash;c.fields=DiskCache.inputs(key,"mods",root);
            c.proofs.put("spout","ab".repeat(32));c.proofs.put("spoutIndices","cd".repeat(32)+":AQ==;");
            c.remember(tip,Set.of("book","Bücher"));
            c.anvils.put(t,Packed.of(new byte[20000]));c.grind=Packed.of(new byte[]{1,2});
            c.suppliers.stacks.add(new SupplierCache.Stack(false,t));
            int[][] roles=new int[SupplierCache.ROLES.length][];roles[0]=new int[]{0,0};
            var entry=new SupplierCache.Entry(roles);
            Object first=new String("recipe"), second=new String("recipe");
            assert !entry.matches(first);
            entry.bind(first);
            assert entry.matches(first) && !entry.matches(second);
            entry.bind(second);
            assert entry.matches(second) && !entry.matches(first);
            c.suppliers.rows.put(row,entry);
            System.out.println("PASS: GT identity rejects equal replacements and supports rebinding");
            var frozen=List.copyOf(entries);
            storage.getSearchResults("key12345",v->{});
            SearchDisk.capture(c,directory,frozen);
            DiskCache.write(file,new DiskCache.Image(c));
            System.out.println("PASS: JVM 1 wrote compressed snapshot");return;
        }
        byte[] data=DiskCache.read(file);
        var c=DiskCache.decode(data,key,hash);
        assert c.proofs.equals(Map.of("spout","ab".repeat(32),"spoutIndices","cd".repeat(32)+":AQ==;"));
        assert !SearchDisk.restore(c,directory,entries.subList(1,entries.size()),values,ids);
        Collections.reverse(entries);
        var modified=new ArrayList<Object>(entries);
        modified.set(0,modified.get(1));
        System.setProperty("recipewire.noSearchPatch","true");
        assert !SearchDisk.restore(c,directory,modified,values,ids);
        System.clearProperty("recipewire.noSearchPatch");
        assert directory.listAll().length==0;
        assert SearchDisk.restore(c,directory,entries,values,ids);
        for(int i=0;i<values.size();i++)assert ids.get(values.get(i))==i;
        
        entries.clear();
        var dirty=storage.getClass().getDeclaredField("readerDirty");dirty.setAccessible(true);dirty.set(storage,true);
        var found=new ArrayList<String>();
        storage.getSearchResults("key12345",found::addAll);
        assert found.equals(List.of("read12345")):found;
        storage.removeAll(found);
        found.clear();
        storage.getSearchResults("key12345",found::addAll);
        assert found.isEmpty();
        storage.put("newterm","replacement");
        storage.getSearchResults("newterm",found::addAll);
        assert found.equals(List.of("replacement"));
        System.out.println("PASS: cross-process Lucene lookup with fresh values");
        var again=new mezz.jei.common.search.LuceneSearchStorage<String>();
        for(int k=0;k<20000;k++){
            int i=(k+913)%20000;String value="again"+i;
            if(i%2==0)again.put("even",value);
            again.put("key"+i,value);
        }
        var pending=(List<?>)SearchTest.field(again,"pending");
        assert SearchDisk.restore(c,(mezz.jei.modshade.org.apache.lucene.store.Directory)SearchTest.field(again,"directory"),
           pending,(List<Object>)SearchTest.field(again,"values"),(Map<Object,Integer>)SearchTest.field(again,"valueIds"));
        pending.clear();dirty.set(again,true);found.clear();
        again.getSearchResults("key12345",found::addAll);
        assert found.equals(List.of("again12345"));
        System.out.println("PASS: reconnect reuses disk index after remove/add in previous storage");
        for(int count:new int[]{20000,20067,19999,21000}){
            var next=new mezz.jei.common.search.LuceneSearchStorage<String>();
            for(int i=count-1;i>=0;i--){
                var value="fresh"+i;
                next.put(i==12345?"changedterm":"key"+i,value);
                if(i%2==0)next.put("even",value);
                if(i==12345)next.put("aliasterm",value);
            }
            var queue=(List<?>)SearchTest.field(next,"pending");
            var dest=(mezz.jei.modshade.org.apache.lucene.store.Directory)SearchTest.field(next,"directory");
            boolean restored=SearchDisk.restore(c,dest,queue,(List<Object>)SearchTest.field(next,"values"),(Map<Object,Integer>)SearchTest.field(next,"valueIds"));
            if(count==21000){assert !restored && dest.listAll().length==0;continue;}
            assert restored;
            queue.clear();dirty.set(next,true);found.clear();
            next.getSearchResults("key12345",found::addAll);assert found.isEmpty():found;
            next.getSearchResults("changedterm",found::addAll);assert found.equals(List.of("fresh12345"));
            found.clear();next.getSearchResults("aliasterm",found::addAll);assert found.equals(List.of("fresh12345"));
            next.removeAll(found);found.clear();next.getSearchResults("changedterm",found::addAll);assert found.isEmpty();
            next.getSearchResults("key19999",found::addAll);assert found.size()==(count>19999?1:0);
            found.clear();next.getSearchResults("key20066",found::addAll);assert found.size()==(count>20066?1:0);
            found.clear();next.getSearchResults("even",found::addAll);assert found.size()==(count+1)/2:found.size();
        }
        System.out.println("PASS: incremental replacement, aliases, additions, shrinking, removal and large-delta fallback");
        c.prepareAnvils();assert c.anvils.get(t).rawLength()==0;
        assert c.fromDisk && c.lookup(tip).equals(Set.of("book","Bücher"));
        assert c.anvils.get(t).unpack().length==20000 && c.grind.unpack()[1]==2;
        assert c.suppliers.stacks.get(0).data().equals(t);
        assert !c.suppliers.rows.get(row).matches("recipe");
        assert Arrays.equals(c.suppliers.rows.get(row).roles[0],new int[]{0,0});
        for(var changed:List.of(new SessionKey("else","recipes","tags",key.config(),1),
            new SessionKey("host","new","tags",key.config(),1),new SessionKey("host","recipes","new",key.config(),1),
            new SessionKey("host","recipes","tags",Map.of(),1)))
            assert DiskCache.decode(data,changed,DiskCache.key(changed,"mods",root))==null;
        assert !hash.equals(DiskCache.key(key,"changed",root));
        Path pack=Files.createDirectories(root.resolve("resourcepacks")).resolve("example.zip");
        Files.writeString(pack,"changed");assert !hash.equals(DiskCache.key(key,"mods",root));Files.delete(pack);
        byte[] bytes=Files.readAllBytes(file);bytes[40]^=2;Files.write(file,bytes);
        try{DiskCache.read(file);throw new AssertionError();}catch(java.io.IOException expected){}
        Files.write(file,Arrays.copyOf(bytes,19));
        try{DiskCache.read(file);throw new AssertionError();}catch(java.io.IOException expected){}
        Files.delete(file);
        System.out.println("PASS: JVM 2 restored NBT, packed bytes, tooltip and supplier data, rejected changed inputs, corruption and truncation");
    }
}
