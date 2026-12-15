package dev.recipewire;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.protocol.login.*;

public class Check {
    static EmbeddedChannel install(byte[] payload,byte[] cached){
        var client=new EmbeddedChannel();
        var pipe=client.pipeline();
        pipe.addLast("decoder",new io.netty.channel.ChannelInboundHandlerAdapter());
        byte[] digest=Store.hash(payload);
        pipe.addAfter("decoder","recipewire_in",new RecipeWire.LoginHook(
            new RecipeWire.Incoming(payload[0]&255,digest,cached),digest));
        pipe.addBefore("decoder","decompress",new CompressionDecoder(256,true));
        pipe.context("decompress").fireChannelRead(new ClientboundGameProfilePacket(
                new com.mojang.authlib.GameProfile(UUID.randomUUID(),"Tester")));
        assert client.readInbound() instanceof ClientboundGameProfilePacket;
        assert pipe.names().indexOf("recipewire_capture")>pipe.names().indexOf("decompress");
        client.attr(Connection.f_129461_).set(ConnectionProtocol.PLAY);
        return client;
    }
    public static void main(String[] args) throws Exception {
        System.clearProperty("recipewire.memoryOnly");
        Path f=Path.of("build/test/temp.bin");
        byte[] raw={1,2,3}, digest=Store.hash(raw);
        Store store=new Store(f);
        store.save(raw);
        assert Arrays.equals(raw,new Store(f).find(digest));
        Files.write(f,new byte[]{3,2,1});
        assert new Store(f).find(digest)==null;
        assert store.find(new byte[32])==null;
        Files.delete(f);
        System.setProperty("recipewire.memoryOnly","true");
        assert !Store.same(List.of(new String("x")), List.of(new String("x")));
        assert !Store.same(List.of("a","b"),List.of("b","a"));
        System.out.println("PASS: disk round trip, corruption, stale hash, identity and order");
        var packet=new ClientboundUpdateRecipesPacket(List.of());
        byte[] bytes=RecipeWire.encode(packet);
        assert bytes.length==2 && bytes[1]==0;
        var fixture=new FriendlyByteBuf(Unpooled.buffer());
        fixture.writeByte(bytes[0]);
        fixture.m_130130_(5000);
        for(int i=0;i<5000;i++){
            fixture.m_130085_(new net.minecraft.resources.ResourceLocation("minecraft","crafting_special_armordye"));
            fixture.m_130085_(new net.minecraft.resources.ResourceLocation("test","sample_"+i));
            fixture.m_130130_(0);
        }
        bytes=ByteBufUtil.getBytes(fixture);
        fixture.release();
        digest=Store.hash(bytes);
        var snap=new RecipeWire.Snapshot(List.of(),bytes,digest);
        for(int i=0;i<5;i++){
            RecipeWire.active=snap;
            var gate=new CompletableFuture<Void>();
            var out=new EmbeddedChannel(new RecipeWire.Outgoing(50,digest,gate));
            if(i==4) {
                out.pipeline().addLast("forge:forge_fixes",new io.netty.channel.ChannelOutboundHandlerAdapter(){
                    @Override public void write(io.netty.channel.ChannelHandlerContext ctx,Object msg,io.netty.channel.ChannelPromise p){
                        assert !(msg instanceof ClientboundUpdateRecipesPacket);
                        ctx.write(msg,p);
                    }
                });
                out.writeOutbound("play");
                assert "play".equals(out.readOutbound());
            }
            var answer=new ServerboundCustomQueryPacket(50,i==0?null:new FriendlyByteBuf(Unpooled.wrappedBuffer(i==1?new byte[32]:digest)));
            out.writeInbound(answer);
            assert gate.isDone();
            if(i==2) RecipeWire.active=new RecipeWire.Snapshot(List.of(),bytes,new byte[32]);
            if(i==3) RecipeWire.active=null;
            out.writeOutbound(packet);
            if(i==3) {assert out.readOutbound()==packet;out.finishAndReleaseAll();continue;}
            ByteBuf wire=out.readOutbound();
            if(i==4) {
                assert Arrays.equals(RecipeWire.reference(digest),ByteBufUtil.getBytes(wire));
                var in=new EmbeddedChannel(new RecipeWire.Incoming(bytes[0]&255,digest,bytes));
                in.attr(Connection.f_129461_).set(ConnectionProtocol.PLAY);
                in.writeInbound(wire);
                wire=in.readInbound();
                in.finishAndReleaseAll();
                out.writeOutbound(packet);
                ByteBuf again=out.readOutbound();
                assert Arrays.equals(bytes,ByteBufUtil.getBytes(again));
                again.release();
            }
            assert Arrays.equals(bytes,ByteBufUtil.getBytes(wire));
            wire.release(); out.finishAndReleaseAll();
        }
        byte[] big=new byte[47942149];
        new Random(123).nextBytes(big);
        big[0]=bytes[0];
        RecipeWire.active=new RecipeWire.Snapshot(List.of(),big,Store.hash(big));
        var server=new EmbeddedChannel(new RecipeWire.Outgoing(2,null,new CompletableFuture<>()));
        server.pipeline().addLast("forge:forge_fixes",new io.netty.channel.ChannelOutboundHandlerAdapter());
        server.writeOutbound("play");server.readOutbound();
        server.writeOutbound(packet);
        var parts=new Parts();
        byte[] full=null;
        ByteBuf piece;
        var client=install(bytes,null);
        var encoder=new EmbeddedChannel(new CompressionEncoder(256));
        encoder.writeOutbound(Unpooled.wrappedBuffer(RecipeWire.announcement(Store.hash(big))));
        client.writeInbound((ByteBuf)encoder.readOutbound());
        assert client.readInbound()==null;
        client.attr(Connection.f_129461_).set(ConnectionProtocol.PLAY);
        int count=0;
        while((piece=server.readOutbound())!=null){
            assert piece.readableBytes()<1050000;
            encoder.writeOutbound(piece.retainedDuplicate());
            client.writeInbound((ByteBuf)encoder.readOutbound());
            ((ByteBuf)client.readInbound()).release();
            full=parts.accept(piece,big[0]&255);piece.release();count++;
        }
        assert Arrays.equals(full,big);
        client.finishAndReleaseAll();
        byte[] restored=null;
        for(int i=0;i<100 && restored==null;i++){
            Thread.sleep(25);
            restored=RecipeWire.STORE.find(Store.hash(big));
        }
        assert Arrays.equals(restored,big);
        var replay=install(big,restored);
        replay.attr(Connection.f_129461_).set(ConnectionProtocol.PLAY);
        encoder.writeOutbound(Unpooled.wrappedBuffer(RecipeWire.reference(Store.hash(big))));
        replay.writeInbound((ByteBuf)encoder.readOutbound());
        encoder.finishAndReleaseAll();
        ByteBuf decoded=replay.readInbound();
        assert Arrays.equals(ByteBufUtil.getBytes(decoded),big);
        decoded.release();replay.finishAndReleaseAll();
        server.finishAndReleaseAll();
        System.out.println("PASS: "+count+" Forge fragments, "+big.length+" bytes");
        byte[] offer=Arrays.copyOf(digest,64);
        byte[] smartHash=Store.hash(big);
        System.arraycopy(smartHash,0,offer,32,32);
        assert Formats.offered(offer,digest) && Formats.offered(offer,smartHash);
        assert !Formats.offered(offer,new byte[32]);
        RecipeWire.active=snap;
        var variant=Formats.smart(snap,()->big);
        assert Formats.smart(snap,()->{throw new AssertionError();})==variant;
        RecipeWire.clear();
        assert Formats.smart(snap,()->big)==null && RecipeWire.enhanced==null;
        System.out.println("PASS: delayed compression, new digest, compressed replay, variant separation and reset");
        SearchTest.run();
        var a13="00".repeat(32);var b13="ff".repeat(32);
        var sig13=FluidAudit.signature(new java.util.ArrayList<>(java.util.List.of(a13,b13,a13)));
        assert sig13.equals(FluidAudit.signature(new java.util.ArrayList<>(java.util.List.of(a13,a13,b13))));
        assert !sig13.equals(FluidAudit.signature(new java.util.ArrayList<>(java.util.List.of(a13,b13,b13))));
        assert !sig13.equals(FluidAudit.signature(new java.util.ArrayList<>(java.util.List.of(a13,b13))));
        var audit13=new WarmCache(null);
        assert FluidAudit.compare(audit13,"spout",a13,a13,5,5);
        assert audit13.proofs.get("spout").equals(a13);
        assert !FluidAudit.compare(audit13,"spout",a13,b13,5,5);
        assert audit13.blocked.contains("spout") && audit13.proofs.isEmpty();
        var scrolls=new Scrolls();
        Object spell=new String("a"),copy=new String("a");
        scrolls.add(spell,1,"first");assert scrolls.get(spell,1).equals("first");
        assert scrolls.get(spell,2)==null && scrolls.get(copy,1)==null;
        scrolls.clear();assert scrolls.get(spell,1)==null;
        System.out.println("PASS: arcane memo separated by identity, level and session");
        System.out.println("PASS: audit mismatch blocks shortcuts and clears prior reference");
        System.out.println("PASS: recipe comparison ignores order but detects changed and missing duplicates");
        WarmTest.verify();
        System.out.println("PASS: missing mod, wrong digest, reload race, disabled, hit and replay");
    }
}
