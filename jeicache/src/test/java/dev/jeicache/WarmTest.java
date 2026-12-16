package dev.jeicache;
import java.util.*;
import java.nio.file.*;
import io.netty.channel.embedded.EmbeddedChannel;
public class WarmTest {
    public static void verify()throws Exception{
        SupplierTest.run();
        var ini=Path.of("jei","client","jei-client.ini").toString();
        assert ConfigValues.supported(ini) && !ConfigValues.supported("jei-client.ini");
        String base=ConfigValues.digest(ini,"[search]\nmode = true\n".getBytes());
        assert base.equals(ConfigValues.digest(ini," # changed\r\n[search]\r\n\r\nmode = true".getBytes()));
        assert !base.equals(ConfigValues.digest(ini,"[search]\nmode = false".getBytes()));
        assert !base.equals(ConfigValues.digest(ini,"[search]\nmode = true # literal".getBytes()));
        System.out.println("PASS: JEI non-setting lines ignored and real changes detected");
        var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try{
            var input=new net.minecraft.nbt.CompoundTag();
            input.m_128359_("id","minecraft:book");
            var other=new net.minecraft.nbt.CompoundTag();
            other.m_128359_("id","minecraft:stone");
            var writer=new Rows.Column();
            writer.writeTag(buf,input);
            int literal=buf.writerIndex();
            writer.writeTag(buf,input.m_6426_());
            writer.writeTag(buf,input);
            assert buf.writerIndex()==literal+2;
            writer.writeTag(buf,other);
            var reader=new Rows.Column();
            int[] remaining={1024};
            var firstTag=reader.readTag(buf,remaining);
            firstTag.m_128359_("id","mutated");
            assert reader.readTag(buf,remaining).equals(input);
            assert reader.readTag(buf,remaining).equals(input);
            assert reader.readTag(buf,remaining).equals(other);
            assert !buf.isReadable();
            buf.clear();buf.writeByte(2);
            try{reader.readTag(buf,remaining);throw new AssertionError();}
            catch(IllegalArgumentException expected){}
            buf.clear();reader=new Rows.Column();
            var again=new Rows.Column();
            again.writeTag(buf,input);again.writeTag(buf,input);
            reader.readTag(buf,remaining);
            try{reader.readTag(buf,new int[]{0});throw new AssertionError();}
            catch(IllegalArgumentException expected){}
            System.out.println("PASS: repeated NBT roundtrip, copy isolation, missing references and expansion limit");
        }finally{buf.release();}
        
        var channel=new EmbeddedChannel();
        byte[] sha=Fingerprint.sha(new byte[]{1,2});
        channel.attr(io.netty.util.AttributeKey.<String>valueOf("recipewire.verifiedDigest")).set(HexFormat.of().formatHex(sha));
        assert SessionKey.consume(channel).equals(HexFormat.of().formatHex(sha));
        assert SessionKey.consume(channel)==null;
        channel.finishAndReleaseAll();
        Path cfg=Files.createTempDirectory(Path.of("build"),"config");
        var first=Fingerprint.config(cfg);
        var auth=Files.createDirectory(cfg.resolve("authagain"));
        var account=Files.writeString(auth.resolve("accounts.json"),"test");
        var graphics=Files.writeString(cfg.resolve("sodiumextras-client.toml"),"test");
        assert Fingerprint.config(cfg).equals(first);
        var otherConfig=Files.writeString(cfg.resolve("accounts.json"),"test");
        assert !Fingerprint.config(cfg).equals(first);
        Files.delete(otherConfig);Files.delete(graphics);Files.delete(account);Files.delete(auth);
        var conn=new EmbeddedChannel();
        assert SessionKey.endpoint(conn)==null;
        conn.attr(io.netty.util.AttributeKey.<java.util.UUID>valueOf("recipewire.profile")).set(UUID.randomUUID());
        String player1=SessionKey.endpoint(conn);
        conn.attr(io.netty.util.AttributeKey.<java.util.UUID>valueOf("recipewire.profile")).set(UUID.randomUUID());
        assert !player1.equals(SessionKey.endpoint(conn));
        conn.finishAndReleaseAll();
        System.out.println("PASS: active player separated, only exact graphics and account paths skipped");
        var group=Files.createDirectory(cfg.resolve("collapsiblegroups"));
        var state=Files.writeString(group.resolve("expand_state.json"),"{}");
        assert Fingerprint.config(cfg).equals(first);
        Files.writeString(state,"{\"open\":true}");
        assert Fingerprint.config(cfg).equals(first);
        for(Path other:List.of(group.resolve("groups.json"),cfg.resolve("expand_state.json"))){
            Files.writeString(other,"{}");
            assert !Fingerprint.config(cfg).equals(first);
            Files.delete(other);
        }
        assert Files.readString(state).contains("true");
        Files.delete(state);Files.delete(group);
        assert Fingerprint.config(cfg).equals(first);
        System.out.println("PASS: group expansion state isolated, neighboring and same-name configs tracked");
        var world=Files.createDirectories(cfg.resolve("jei/world/server/Minecraft Server (test)"));
        for(String name:List.of("bookmarks.json","lookupHistory.ini")){
            var f=Files.writeString(world.resolve(name),"initial");
            assert Fingerprint.config(cfg).equals(first);
            Files.writeString(f,"changed");
            assert Fingerprint.config(cfg).equals(first);
            assert Files.readString(f).equals("changed");
            Files.delete(f);
            assert Fingerprint.config(cfg).equals(first);
            var other=Files.writeString(cfg.resolve(name),"different");
            assert !Fingerprint.config(cfg).equals(first);
            Files.delete(other);
        }
        var actual=Files.writeString(world.resolve("settings.ini"),"option=true");
        var settings=Fingerprint.config(cfg);
        assert !settings.equals(first);
        Files.writeString(actual,"option=false");
        assert !settings.equals(Fingerprint.config(cfg));
        Files.delete(actual);
        for(Path d=world;!d.equals(cfg);d=d.getParent())Files.delete(d);
        System.out.println("PASS: per-server JEI bookmark/history changes ignored, settings and unrelated same names still tracked");
        Files.writeString(cfg.resolve("custom.toml"),"a=1");
        Path file=cfg.resolve("custom.toml");
        var before=Fingerprint.config(cfg);
        assert Fingerprint.differences(first,before).equals(List.of("added custom.toml"));
        var time=Files.getLastModifiedTime(file);
        Files.writeString(file,"a=1");
        Files.setLastModifiedTime(file,java.nio.file.attribute.FileTime.fromMillis(time.toMillis()-60000));
        var after=Fingerprint.config(cfg);
        assert !time.equals(Files.getLastModifiedTime(file));
        assert new SessionKey("host","recipes","tags",before,1).equals(new SessionKey("host","recipes","tags",after,1));
        Files.writeString(file,"a=2");
        Files.setLastModifiedTime(file,time);
        var edit=Fingerprint.config(cfg);
        assert !edit.equals(before);
        assert Fingerprint.differences(before,edit).equals(List.of("modified custom.toml"));
        assert Fingerprint.differences(edit,first).equals(List.of("removed custom.toml"));
        System.out.println("PASS: timestamp-only rewrite preserved session key, same-size timestamp-preserved edit detected, added/modified/removed paths");
        byte[] random=new byte[500000];
        new Random(42).nextBytes(random);
        assert Arrays.equals(random,Packed.of(random).unpack());
        Arrays.fill(random,150000,random.length,(byte)0);
        var packed=Packed.of(random);
        assert packed.bytes().length<random.length && Arrays.equals(random,packed.unpack());
        packed.bytes()[10]^=1;
        try{packed.unpack();throw new AssertionError();}catch(IllegalArgumentException expected){}
        System.out.println("PASS: raw and compressed round trips and damaged compressed data rejection");
        Files.delete(cfg.resolve("custom.toml"));Files.delete(cfg);
        assert Rows.decode(Rows.encode(List.of(),false),mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe.class).isEmpty();
        var id=new net.minecraft.resources.ResourceLocation("test","row");
        var a=new mezz.jei.library.plugins.vanilla.anvil.AnvilRecipe(List.of(),List.of(),List.of(),id);
        var bytes=Rows.encode(List.of(a),false);
        var copy=Rows.decode(bytes,mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe.class).get(0);
        assert copy!=a && copy.getUid().equals(id);
        var g=new mezz.jei.library.plugins.vanilla.grindstone.GrindstoneRecipe(List.of(),List.of(),List.of(),-1,-1,id);
        var raw=Rows.encode(Collections.nCopies(74084,g),true);
        var saved=Packed.of(raw);
        assert saved.cost()<raw.length;
        System.out.println("Synthetic repeated empty row bytes "+raw.length+" compressed "+saved.bytes().length);
        var rows=Rows.decode(saved.unpack(),mezz.jei.api.recipe.vanilla.IJeiGrindstoneRecipe.class);
        assert rows.size()==74084 && rows.get(74083).getUid().equals(id) && rows.get(0)!=rows.get(1);
        try{Rows.decode(Arrays.copyOf(bytes,bytes.length-1),mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe.class);throw new AssertionError();}
        catch(RuntimeException expected){}
        System.out.println("PASS: digest handoff, config invalidation, anvil and 74084 grindstone rows with empty stack lists, truncated data rejection");
    }
}
