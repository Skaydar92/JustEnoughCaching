package dev.jeicache;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

final class DiskCache {
    static final Path FILE=Path.of("recipewire-cache","jei-v9.bin");
    static final int MAGIC=0x52574a09, MAX=192<<20;
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("jeicache");
    private static final ExecutorService IO=Executors.newSingleThreadExecutor(r->{
        var t=new Thread(r,"RecipeWire disk");t.setDaemon(true);return t;
    });
    private static CompletableFuture<String> mods;
    private static CompletableFuture<byte[]> pending;
    private static volatile CompletableFuture<WarmCache> staged;
    private static volatile boolean attempted;
    // Start only once a remote login succeeds. Never touch live stacks or registries here.
    static synchronized void prepare(){
        if(attempted || staged!=null || pending==null)return;
        staged=pending.thenApplyAsync(data->{
            if(data==null)return null;
            long start=System.nanoTime();
            try{
                WarmCache c=decode(data,null,null);
                if(c!=null)c.prepareAnvils();
                LOG.info("JEI disk prepared in {} ms, awaiting validation",(System.nanoTime()-start)/1000000);
                return c;
            }catch(Exception e){LOG.warn("JEI disk decode failed, rebuilding",e);return null;}
        },IO);
        pending=null;
    }
    static boolean enabled(){
        for(String opt:List.of("disabled","noWarm","memoryOnly","noDiskJei"))
            if(dev.jeicache.Settings.flag("recipewire."+opt))return false;
        return true;
    }
    static void preload(){
        if(!enabled())return;
        mods=CompletableFuture.supplyAsync(()->{
            try{return tree(Path.of("mods"),true);}
            catch(Exception e){throw new CompletionException(e);}
        },IO);
        pending=CompletableFuture.supplyAsync(()->{
            try{return read(FILE);}
            catch(Exception e){LOG.warn("JEI disk file rejected, rebuilding",e);return null;}
        },IO);
    }
    static String tree(Path base,boolean jars)throws Exception{
        var f=new Fingerprint();
        if(Files.notExists(base))return f.finish();
        var digest=MessageDigest.getInstance("SHA-256");
        byte[] buffer=new byte[65536];
        try(var walk=Files.walk(base,FileVisitOption.FOLLOW_LINKS)){
            for(Path p:walk.filter(x->!Files.isDirectory(x)).sorted().toList()){
                if(jars && !p.toString().toLowerCase(Locale.ROOT).endsWith(".jar"))continue;
                if(!Files.isRegularFile(p))throw new IOException("Unexpected file in "+base);
                f.value(base.relativize(p));
                try(var in=Files.newInputStream(p)){
                    for(int n;(n=in.read(buffer))!=-1;)digest.update(buffer,0,n);
                }
                f.value(HexFormat.of().formatHex(digest.digest()));
            }
        }
        return f.finish();
    }
    static String hash(String value){
        var f=new Fingerprint();f.value(value);return f.finish();
    }
    static Map<String,String> inputs(SessionKey k,String modHash,Path root)throws Exception{
        var fields=new TreeMap<String,String>();
        fields.put("version",hash("0.21.0-alpha.1"));
        fields.put("mods",hash(modHash));
        int split=k.endpoint().lastIndexOf('|');
        fields.put("endpoint",hash(split<0?k.endpoint():k.endpoint().substring(0,split)));
        fields.put("player",hash(split<0?"":k.endpoint().substring(split+1)));
        fields.put("recipes",hash(k.recipes()));
        fields.put("registry/tags",hash(k.registries()));
        k.config().forEach((path,value)->fields.put("config/"+hash(path),hash(value)));
        for(String dir:List.of("resourcepacks","server-resource-packs","scripts","kubejs/client_scripts","kubejs/startup_scripts","kubejs/server_scripts","kubejs/assets","kubejs/data")){
            fields.put(dir,tree(root.resolve(dir),false));
        }
        Path options=root.resolve("options.txt");
        var selected=new Fingerprint();
        if(Files.exists(options))for(String line:Files.readAllLines(options))
            if(line.startsWith("lang:")||line.startsWith("resourcePacks:")||line.startsWith("incompatibleResourcePacks:")||line.startsWith("advancedItemTooltips:"))selected.value(line);
        fields.put("options",selected.finish());
        for(String option:List.of("smallCache","noSuppliers","noTips","noGT"))fields.put(option,hash(Boolean.toString(dev.jeicache.Settings.flag("recipewire."+option))));
        return Collections.unmodifiableMap(fields);
    }
    static String fingerprint(Map<String,String> fields){
        var f=new Fingerprint();
        new TreeMap<>(fields).forEach((k,v)->{f.value(k);f.value(v);});
        return f.finish();
    }
    static String key(SessionKey k,String modHash,Path root)throws Exception{
        return fingerprint(inputs(k,modHash,root));
    }
    static List<String> reasons(Map<String,String> old,Map<String,String> now,SessionKey session){
        var names=new HashMap<String,String>();
        for(String path:session.config().keySet())names.put("config/"+hash(path),path.replaceAll("[\\p{Cntrl}]","?"));
        var changed=new ArrayList<String>();
        var keys=new TreeSet<>(now.keySet());keys.addAll(old.keySet());
        for(String k:keys)if(!Objects.equals(old.get(k),now.get(k))){
            if(k.startsWith("config/")){
                if(!now.containsKey(k))changed.add("removed config (name hashed)");
                else changed.add((old.containsKey(k)?"modified ":"added ")+names.get(k));
            }else changed.add(now.containsKey(k)?k:"removed field");
        }
        return changed;
    }
    static WarmCache loadOnce(SessionKey k){
        var empty=new WarmCache(k);
        if(!enabled() || mods==null || attempted)return empty;
        prepare();
        attempted=true;
        long start=System.nanoTime();
        try{
            empty.fields=inputs(k,mods.get(5,TimeUnit.SECONDS),Path.of("."));
            empty.diskKey=fingerprint(empty.fields);
            var result=staged.get(1500,TimeUnit.MILLISECONDS);
            if(result!=null){
                if(empty.diskKey.equals(result.diskKey)){
                    result.key=k;
                    LOG.info("JEI disk validated on login in {} ms",(System.nanoTime()-start)/1000000);
                    return result;
                }
                var changes=reasons(result.fields,empty.fields,k);
                LOG.info("JEI disk MISS, {} inputs changed",changes.size());
                changes.stream().limit(30).forEach(x->LOG.info("JEI disk change {}",x));
            }else LOG.info("JEI disk MISS, no usable snapshot");
        }catch(Exception e){LOG.warn("JEI disk restore skipped, building normally",e);}
        finally{pending=null;staged=null;}
        return empty;
    }
    record Image(String key,Map<String,String> fields,Map<CompoundTag,Packed> anvils,Packed grind,Map<WarmCache.Tip,String[]> tips,
                 List<SupplierCache.Stack> stacks,Map<SupplierCache.Key,int[][]> rows,Map<String,Map<String,byte[]>> search,Map<String,String> proofs){
        Image(WarmCache c){
            this(c.diskKey,c.fields,new HashMap<>(c.anvils),c.grind,new HashMap<>(c.tips),
                List.copyOf(c.suppliers.stacks),c.suppliers.snapshotRows(),Map.copyOf(c.search),Map.copyOf(c.proofs));
        }
    }
    static void save(WarmCache c){
        if(c.diskKey==null || c.fromDisk || c.queued || !enabled() || c.anvils.isEmpty() && c.tips.isEmpty())return;
        c.queued=true;
        var image=new Image(c);
        IO.execute(()->{
            try{
                write(FILE,image);
                LOG.info("JEI disk saved {} MiB, {} anvil inputs, {} tooltips, {} suppliers",Files.size(FILE)>>20,image.anvils.size(),image.tips.size(),image.rows.size());
            }catch(Exception e){LOG.warn("JEI disk save failed, keeping RAM cache",e);}
        });
    }
    static byte[] read(Path file)throws Exception{
        if(Files.notExists(file))return null;
        long len=Files.size(file);
        if(len<37 || len>MAX)throw new IOException("Invalid snapshot length");
        try(var in=new DataInputStream(Files.newInputStream(file))){
            if(in.readInt()!=MAGIC)throw new IOException("Unknown snapshot format");
            byte[] expected=new byte[32];in.readFully(expected);
            byte[] data=new byte[(int)len-36];in.readFully(data);
            if(in.read()!=-1 || !MessageDigest.isEqual(expected,Fingerprint.sha(data)))throw new IOException("Bad snapshot checksum");
            return data;
        }
    }
    static void write(Path file,Image image)throws Exception{
        Files.createDirectories(file.getParent());
        Path tmp=Files.createTempFile(file.getParent(),"jei-",".tmp");
        try{
            var hash=MessageDigest.getInstance("SHA-256");
            try(var out=new FileOutputStream(tmp.toFile())){
                out.write(new byte[36]);
                var def=new Deflater(Deflater.BEST_SPEED);
                try(var d=new DataOutputStream(new BufferedOutputStream(new DeflaterOutputStream(new DigestOutputStream(out,hash),def,65536),65536))){
                    encode(d,image);
                }finally{def.end();}
            }
            if(Files.size(tmp)>MAX)throw new IOException("Snapshot too large");
            try(var fileOut=new RandomAccessFile(tmp.toFile(),"rw")){
                fileOut.writeInt(MAGIC);fileOut.write(hash.digest());fileOut.getFD().sync();
            }
            Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }finally{Files.deleteIfExists(tmp);}
    }
    static void strings(DataOutputStream d,Collection<String> items)throws IOException{
        d.writeInt(items.size());for(String s:items)d.writeUTF(s);
    }
    static void packed(DataOutputStream d,Packed p)throws IOException{
        d.writeInt(p.rawLength());d.writeInt(p.bytes().length);d.write(p.bytes());
    }
    static void encode(DataOutputStream d,Image c)throws IOException{
        d.writeUTF(c.key);
        for(String kind:List.of("spout"))d.writeUTF(c.proofs.getOrDefault(kind,""));
        d.writeUTF(c.proofs.getOrDefault("spoutIndices",""));
        d.writeInt(c.fields.size());
        for(var e:c.fields.entrySet()){d.writeUTF(e.getKey());d.writeUTF(e.getValue());}
        d.writeInt(c.anvils.size());
        for(var e:c.anvils.entrySet()){NbtIo.m_128941_(e.getKey(),d);packed(d,e.getValue());}
        d.writeBoolean(c.grind!=null);if(c.grind!=null)packed(d,c.grind);
        d.writeInt(c.tips.size());
        for(var e:c.tips.entrySet()){
            var k=e.getKey();NbtIo.m_128941_(k.data(),d);strings(d,k.names());strings(d,k.mods());
            d.writeBoolean(k.advanced());strings(d,Arrays.asList(e.getValue()));
        }
        d.writeInt(c.stacks.size());
        for(var s:c.stacks){d.writeBoolean(s.fluid());NbtIo.m_128941_(s.data(),d);}
        d.writeInt(c.rows.size());
        for(var e:c.rows.entrySet()){
            var k=e.getKey();d.writeUTF(k.category().toString());d.writeUTF(k.recipe().toString());
            d.writeUTF(k.impl());d.writeUTF(k.handler());d.writeInt(k.mask());
            for(int[] group:e.getValue()){
                d.writeInt(group==null?0:group.length);
                if(group!=null)for(int id:group)d.writeInt(id);
            }
        }
        d.writeInt(c.search.size());
        for(var index:c.search.entrySet()){
            d.writeUTF(index.getKey());d.writeInt(index.getValue().size());
            for(var file:index.getValue().entrySet()){
                d.writeUTF(file.getKey());d.writeInt(file.getValue().length);d.write(file.getValue());
            }
        }
    }
    static int limit(int n,int max)throws IOException{
        if(n<0 || n>max)throw new IOException("Invalid snapshot field");
        return n;
    }
    static CompoundTag tag(DataInputStream d)throws IOException{
        var t=NbtIo.m_128934_(d,new NbtAccounter(65536));
        limit(t.m_263179_(),16384);return t;
    }
    static Packed packed(DataInputStream d,int max)throws IOException{
        int raw=limit(d.readInt(),max);
        byte[] bytes=new byte[limit(d.readInt(),max)];d.readFully(bytes);
        return new Packed(raw,bytes);
    }
    static List<String> strings(DataInputStream d)throws IOException{
        int count=limit(d.readInt(),4096);var out=new ArrayList<String>(count);
        for(int i=0;i<count;i++)out.add(d.readUTF());
        return List.copyOf(out);
    }
    static WarmCache decode(byte[] data,SessionKey session,String expected)throws IOException{
        var c=new WarmCache(session);
        try(var d=new DataInputStream(new BufferedInputStream(new InflaterInputStream(new ByteArrayInputStream(data)),65536))){
            String stored=d.readUTF();
            if(expected!=null && !expected.equals(stored))return null;
            if(!stored.matches("[0-9a-f]{64}"))throw new IOException("Invalid snapshot key");
            c.diskKey=stored;
            for(String kind:List.of("spout")){
                var proof=d.readUTF();
                if(!proof.isEmpty()){
                    if(!proof.matches("[0-9a-f]{64}"))throw new IOException("Invalid Create reference");
                    c.proofs.put(kind,proof);
                }
            }
            String indices=d.readUTF();
            if(!indices.isEmpty() && c.proofs.containsKey("spout"))c.proofs.put("spoutIndices",indices);
            int fields=limit(d.readInt(),50000);
            var manifest=new TreeMap<String,String>();
            for(int i=0;i<fields;i++){
                String name=d.readUTF(),value=d.readUTF();
                if(name.length()>128 || value.length()!=64 || manifest.put(name,value)!=null)throw new IOException("Invalid snapshot field");
            }
            if(!fingerprint(manifest).equals(stored))throw new IOException("Snapshot key mismatch");
            c.fields=Collections.unmodifiableMap(manifest);
            int n=limit(d.readInt(),250000);
            for(int i=0;i<n;i++){
                var k=tag(d);var p=packed(d,4194304);
                c.used+=128L+k.m_263179_()+p.cost();
                if(c.used>WarmCache.LIMIT || c.anvils.put(k,p)!=null)throw new IOException("Invalid anvil data");
            }
            if(d.readBoolean()){
                c.grind=packed(d,67108864);c.used+=c.grind.cost();
                if(c.used>WarmCache.LIMIT)throw new IOException("Invalid grind data");
            }
            n=limit(d.readInt(),400000);
            for(int i=0;i<n;i++){
                var k=new WarmCache.Tip(tag(d),strings(d),strings(d),d.readBoolean());
                c.remember(k,new LinkedHashSet<>(strings(d)));
                if(c.tips.size()!=i+1)throw new IOException("Invalid tooltip");
            }
            var s=c.suppliers;
            n=limit(d.readInt(),400000);
            for(int i=0;i<n;i++){
                var stack=new SupplierCache.Stack(d.readBoolean(),tag(d));
                s.used+=160L+stack.data().m_263179_();
                if(s.used>SupplierCache.LIMIT || s.ids.put(stack,i)!=null)throw new IOException("Invalid ingredient");
                s.stacks.add(stack);
            }
            n=limit(d.readInt(),500000);
            for(int i=0;i<n;i++){
                var k=new SupplierCache.Key(new ResourceLocation(d.readUTF()),new ResourceLocation(d.readUTF()),d.readUTF(),d.readUTF(),d.readInt());
                int[][] row=new int[SupplierCache.ROLES.length][];
                s.used+=256+(k.category().toString().startsWith("gtceu:")?96:0);
                for(int r=0;r<row.length;r++){
                    int len=limit(d.readInt(),4096);if(len==0)continue;
                    row[r]=new int[len];s.used+=24L+4L*len;
                    for(int j=0;j<len;j++)row[r][j]=limit(d.readInt(),s.stacks.size()-1);
                }
                if(s.used>SupplierCache.LIMIT || s.rows.put(k,new SupplierCache.Entry(row))!=null)throw new IOException("Invalid supplier");
            }
            int remaining=SearchDisk.MAX;
            for(int i=limit(d.readInt(),6);i>0;i--){
                String digest=d.readUTF();
                var files=new TreeMap<String,byte[]>();
                for(int j=limit(d.readInt(),128);j>0;j--){
                    String name=d.readUTF();
                    if(!name.matches("[a-zA-Z0-9_.-]{1,128}"))throw new IOException("Invalid search file");
                    int size=limit(d.readInt(),remaining);remaining-=size;
                    byte[] dataFile=new byte[size];d.readFully(dataFile);files.put(name,dataFile);
                }
                c.search.put(digest,files);
            }
            if(d.read()!=-1)throw new IOException("Trailing data");
            c.fromDisk=true;return c;
        }
    }
}
