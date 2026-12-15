package dev.recipewire;
import java.nio.file.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
public class ProcessTest {
    public static void main(String[] args)throws Exception{
        if(!Files.exists(Path.of("sandbox-marker")))throw new AssertionError();
        DiskCache.preload();
        DiskCache.prepare();
        DiskCache.prepare();
        var c=DiskCache.loadOnce(new SessionKey(args[0].equals("different-player")?"host|player2":"host|player1","recipes","tags",Fingerprint.config(Path.of("config")),1));
        var t=new CompoundTag();t.m_128359_("id","minecraft:book");
        var key=new WarmCache.Tip(t,List.of("Book"),List.of("Minecraft"),false);
        if(args[0].equals("create")){
            assert !c.fromDisk && c.diskKey!=null;
            c.remember(key,Set.of("book"));
            DiskCache.save(c);
            for(int i=0;i<200 && !Files.exists(DiskCache.FILE);i++)Thread.sleep(50);
            assert Files.exists(DiskCache.FILE);
        }else if(args[0].equals("hit")){
            assert c.key.endpoint().equals("host|player1") && c.fromDisk && c.lookup(key).equals(Set.of("book"));
        }else assert !c.fromDisk && c.lookup(key)==null;
        System.out.println("PASS: disk lifecycle "+args[0]);
    }
}
