package dev.jeicache;

import java.nio.file.*;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;

final class Fingerprint {
    private final MessageDigest md;
    Fingerprint(){
        try{md=MessageDigest.getInstance("SHA-256");}
        catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    static byte[] sha(byte[] bytes){return new Fingerprint().md.digest(bytes);}
    void number(int n){for(int i=0;i<32;i+=8)md.update((byte)(n>>>i));}
    void value(Object s){byte[] b=s.toString().getBytes(StandardCharsets.UTF_8);number(b.length);md.update(b);}
    String finish(){return HexFormat.of().formatHex(md.digest());}
    <T> void registry(Registry<T> r){
        value(r.m_123023_());
        var ids=new ArrayList<>(r.m_6566_());
        Collections.sort(ids);
        number(ids.size());
        for(var id:ids){value(id);number(r.m_7447_(r.m_7745_(id)));}
        var tags=r.m_203612_().sorted(Comparator.comparing(t->t.getFirst().toString())).toList();
        number(tags.size());
        for(var entry:tags){
            value(entry.getFirst());
            for(var h:entry.getSecond())number(r.m_7447_(h.m_203334_()));
            number(-1);
        }
    }
    static String registries(RegistryAccess a){
        var fp=new Fingerprint();
        var seen=Collections.newSetFromMap(new IdentityHashMap<Registry<?>,Boolean>());
        a.m_206193_().sorted(Comparator.comparing(e->e.f_206233_().toString())).forEach(e->{
            if(seen.add(e.f_206234_()))fp.registry(e.f_206234_());
        });
        if(seen.add(BuiltInRegistries.f_257033_))fp.registry(BuiltInRegistries.f_257033_);
        if(seen.add(BuiltInRegistries.f_256876_))fp.registry(BuiltInRegistries.f_256876_);
        return fp.finish();
    }
    static boolean uiState(Path relative){
        if(relative.equals(Path.of("authagain","accounts.json")) ||
           relative.equals(Path.of("sodiumextras-client.toml")))return true;
        if(relative.equals(Path.of("collapsiblegroups","expand_state.json")))return true;
        if(relative.getNameCount()!=5 || !relative.startsWith(Path.of("jei","world","server")))return false;
        String file=relative.getFileName().toString();
        return file.equals("bookmarks.json") || file.equals("lookupHistory.ini");
    }
    static Map<String,String> config(Path base)throws java.io.IOException{
        var files=new TreeMap<String,String>();
        if(Files.notExists(base))return Map.of();
        var pattern=java.util.regex.Pattern.compile("(?i).*\\.(toml|cfg|json|json5|ini|properties|yaml|yml)$");
        byte[] buffer=new byte[32768];
        try(var paths=Files.walk(base,6)){
            for(Path f:paths.filter(p->pattern.matcher(p.getFileName().toString()).matches()).toList()){
                if(uiState(base.relativize(f)))continue;
                var attr=Files.readAttributes(f,java.nio.file.attribute.BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);
                if(!attr.isRegularFile())continue;
                var fp=new Fingerprint();
                try(var in=Files.newInputStream(f,LinkOption.NOFOLLOW_LINKS)){
                    String relative=base.relativize(f).toString();
                    if(attr.size()<=4194304 && ConfigValues.supported(relative)){
                        files.put(relative,ConfigValues.digest(relative,in.readAllBytes()));
                        continue;
                    }
                    for(int n;(n=in.read(buffer))!=-1;)fp.md.update(buffer,0,n);
                }
                files.put(base.relativize(f).toString(),fp.finish());
            }
        }
        return Collections.unmodifiableMap(files);
    }
    static List<String> differences(Map<String,String> old,Map<String,String> now){
        var paths=new TreeSet<>(old.keySet());
        paths.addAll(now.keySet());
        var changes=new ArrayList<String>();
        for(String path:paths){
            if(Objects.equals(old.get(path),now.get(path)))continue;
            String action=!old.containsKey(path)?"added ":!now.containsKey(path)?"removed ":"modified ";
            changes.add(action+path.replaceAll("\\p{Cntrl}","?"));
        }
        return changes;
    }
}
