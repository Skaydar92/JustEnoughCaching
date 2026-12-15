package dev.recipewire;

import io.netty.buffer.*;
import io.netty.channel.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.network.*;
import net.minecraft.network.protocol.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.protocol.login.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.player.PlayerNegotiationEvent;
import net.minecraftforge.event.server.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.*;
import org.slf4j.*;

@Mod("recipewire")
public final class RecipeWire {
    static final Logger LOG = LoggerFactory.getLogger("recipewire");
    static final ResourceLocation ID = new ResourceLocation("recipewire","v3");
    static final Store STORE = new Store(Path.of("recipewire-cache","last-v3.bin"));
    static final AtomicInteger NEXT = new AtomicInteger(0x52430000);
    static volatile Snapshot active, enhanced;
    static volatile ThreadLocal<?> smartFlag;
    static synchronized void clear(){ active=null; enhanced=null; }
    record Snapshot(List<?> recipes, byte[] frame, byte[] digest) {}

    public RecipeWire() {
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener(this::start);
        bus.addListener(this::reload);
        bus.addListener(this::stop);
        bus.addListener(this::login);
        NetworkRegistry.newEventChannel(ID, () -> "1", v -> true, v -> true)
            .addListener(this::offer);
        LOG.info("Recipe Wire Cache 0.14.0 loaded");
        if(net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient() && net.minecraftforge.fml.ModList.get().isLoaded("jei")) DiskCache.preload();
    }

    private void start(ServerStartedEvent e) { smartFlag=Formats.detect(); refresh(e.getServer()); }
    private void stop(ServerStoppingEvent e) { clear(); }
    private void reload(OnDatapackSyncEvent e) {
        if (e.getPlayer() == null) refresh(e.getPlayerList().m_7873_());
    }

    static byte[] encode(Packet<?> packet) {
        var out = new FriendlyByteBuf(Unpooled.buffer(256,Store.LIMIT));
        try {
            int id = ConnectionProtocol.PLAY.m_264521_(PacketFlow.CLIENTBOUND,packet);
            if (id < 0) throw new IllegalStateException("unknown packet");
            out.m_130130_(id);
            packet.m_5779_(out);
            return ByteBufUtil.getBytes(out);
        } finally { out.release(); }
    }

    static byte[] reference(byte[] digest) {
        var buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(digest));
        try { return encode(new ClientboundCustomPayloadPacket(ID,buf)); }
        finally { buf.release(); }
    }

    static void refresh(MinecraftServer server) {
        clear();
        if (!server.m_6982_() || Boolean.getBoolean("recipewire.disabled")) return;
        long start = System.nanoTime();
        try {
            var packet = new ClientboundUpdateRecipesPacket(server.m_129894_().m_44051_());
            byte[] frame = encode(packet);
            active = new Snapshot(List.copyOf(packet.m_133644_()), frame, Store.hash(frame));
            LOG.info("Cached {} recipes, {} bytes in {} ms", active.recipes.size(),frame.length,
                    (System.nanoTime()-start)/1000000);
        } catch (RuntimeException ex) { LOG.warn("Using normal recipe sync until reload",ex); }
    }

    private void login(PlayerNegotiationEvent event) {
        Snapshot snap = active;
        Connection conn = event.getConnection();
        if (snap == null || conn.m_129531_()) return;
        Channel ch = conn.channel();
        if (ch.pipeline().get("encoder") == null || ch.pipeline().get("decoder") == null) return;
        int index = NEXT.getAndIncrement();
        boolean query = !Boolean.getBoolean("recipewire.serverOnly");
        var gate = new CompletableFuture<Void>();
        Snapshot alt=enhanced;
        byte[] offer=snap.digest;
        if(alt!=null && alt.recipes==snap.recipes){
            offer=Arrays.copyOf(snap.digest,64);
            System.arraycopy(alt.digest,0,offer,32,32);
        }
        var handler = new Outgoing(index, query ? offer : null,gate);
        ch.pipeline().addAfter("encoder","recipewire_out",handler);
        if (!query) return;
        event.enqueueWork(gate.orTimeout(5,TimeUnit.SECONDS).exceptionally(ex -> null));
        conn.m_129512_(new ClientboundCustomQueryPacket(index,ID,
            new FriendlyByteBuf(Unpooled.wrappedBuffer(offer))));
    }

    static final class Outgoing extends ChannelDuplexHandler {
        final int index;
        final CompletableFuture<Void> gate;
        byte[] offered;
        boolean hit, frontInstalled, negotiated;
        byte[] selected;
        Outgoing(int index, byte[] offered, CompletableFuture<Void> gate) {
            this.index=index; this.offered=offered; this.gate=gate;
        }
        @Override public void channelRead(ChannelHandlerContext ctx,Object msg) throws Exception {
            if (offered != null && msg instanceof ServerboundCustomQueryPacket reply && reply.getIndex()==index) {
                FriendlyByteBuf b = reply.getInternalData();
                try {
                    negotiated=!gate.isDone() && b!=null && (b.readableBytes()==32 ||
                        (b.readableBytes()==1 && b.getByte(b.readerIndex())==3));
                    if(negotiated && b.readableBytes()==32) selected=ByteBufUtil.getBytes(b);
                    hit=selected!=null && Formats.offered(offered,selected);
                } finally {
                    if (b != null) b.release();
                    gate.complete(null);
                }
                return;
            }
            ctx.fireChannelRead(msg);
        }
        @Override public void write(ChannelHandlerContext ctx,Object msg,ChannelPromise promise) throws Exception {
            // Forge registers the splitter only after login negotiation. Its size check
            // serializes every recipe packet, so intercept before that check on outbound writes.
            if (!frontInstalled && ctx.pipeline().get("forge:forge_fixes") != null) {
                ctx.pipeline().addAfter("forge:forge_fixes","recipewire_front",new ChannelOutboundHandlerAdapter() {
                    @Override public void write(ChannelHandlerContext front,Object value,ChannelPromise p) throws Exception {
                        forward(front,value,p);
                    }
                });
                frontInstalled = true;
            }
            if (frontInstalled) ctx.write(msg,promise);
            else forward(ctx,msg,promise);
        }
        private void forward(ChannelHandlerContext ctx,Object msg,ChannelPromise promise) throws Exception {
            if (msg instanceof ClientboundUpdateRecipesPacket packet) {
                Snapshot s = active;
                boolean smart=smartFlag!=null && Boolean.TRUE.equals(smartFlag.get());
                if(smart && s!=null && packet.getClass()==ClientboundUpdateRecipesPacket.class &&
                        Store.same(s.recipes,packet.m_133644_())){
                    try {s=Formats.smart(s,()->encode(packet));}
                    catch(RuntimeException e){LOG.warn("Using Forge for ModernFix packet",e);s=null;}
                }
                boolean useRef = hit && s != null && Arrays.equals(selected,s.digest);
                hit=false;
                if (s != null && s.frame.length <= Store.LIMIT && packet.getClass()==ClientboundUpdateRecipesPacket.class &&
                        Store.same(s.recipes,packet.m_133644_())) {
                    // A first smart transfer may be generated after the login offer.
                    if(smart && !useRef && negotiated && !Formats.offered(offered,s.digest)){
                        ctx.write(Unpooled.wrappedBuffer(announcement(s.digest)));
                    }
                    LOG.info("Recipe encoding {} digest {}",smart?"ModernFix":"standard",shortHash(s.digest));
                    byte[] data = useRef ? reference(s.digest) : s.frame;
                    LOG.info("Recipe sync {} ({} bytes before compression)",useRef?"HIT":"FULL",data.length);
                    if (data.length > 8*1024*1024) {
                        if (frontInstalled) Parts.send(ctx,data,promise);
                        else ctx.write(msg,promise);
                    } else ctx.write(Unpooled.wrappedBuffer(data).asReadOnly(),promise);
                    return;
                }
                LOG.info("Recipe set differs, using standard encoder");
            }
            ctx.write(msg,promise);
        }
    }

    static String shortHash(byte[] value){return HexFormat.of().formatHex(value,0,6);}
    static byte[] announcement(byte[] digest){
        byte[] data=new byte[33];data[0]=3;System.arraycopy(digest,0,data,1,32);
        return reference(data);
    }
    private void offer(NetworkEvent.ServerCustomPayloadLoginEvent event) {
        var context = event.getSource().get();
        var conn = context.getNetworkManager();
        var buf = event.getPayload();
        if (buf == null || (buf.readableBytes()!=32 && buf.readableBytes()!=64) || Boolean.getBoolean("recipewire.disabled")) return;
        var pipeline = conn.channel().pipeline();
        if (pipeline.get("decoder")==null || pipeline.get("recipewire_in")!=null) return;
        byte[] offered=ByteBufUtil.getBytes(buf);
        byte[] digest=Arrays.copyOf(offered,32);
        long lookup = System.nanoTime();
        byte[] cached = STORE.find(digest);
        if(cached==null && offered.length==64){
            digest=Arrays.copyOfRange(offered,32,64);
            cached=STORE.find(digest);
        }
        LOG.info("Recipe lookup {} in {} ms", cached==null?"MISS":"HIT",(System.nanoTime()-lookup)/1000000);
        // Only replay a frame with the local recipe packet ID.
        int id = ConnectionProtocol.PLAY.m_264521_(PacketFlow.CLIENTBOUND,
                new ClientboundUpdateRecipesPacket(List.of()));
        if (id < 0 || id >= 128) return;
        if (cached != null && (cached[0]&255)!=id) cached=null;
        pipeline.addAfter("decoder","recipewire_in",new LoginHook(new Incoming(id,digest,cached),offered));
        context.setPacketHandled(true);
        conn.m_129512_(new ServerboundCustomQueryPacket(event.getLoginIndex(),new FriendlyByteBuf(Unpooled.wrappedBuffer(cached==null?new byte[]{3}:digest))));
    }

    // Compression is installed during login, immediately before decoder.
    // Wait for the decoded login-success packet before inserting our byte observer.
    static final class LoginHook extends ChannelInboundHandlerAdapter {
        final Incoming next;
        LoginHook(Incoming next,byte[] offered){this.next=next;next.offers=offered;}
        @Override public void channelRead(ChannelHandlerContext ctx,Object msg){
            if(msg instanceof ClientboundGameProfilePacket profile){
                SessionKey.profile(ctx.channel(),profile.m_134774_().getId());
                DiskCache.prepare();
                ctx.pipeline().addBefore("decoder","recipewire_capture",next);
                LOG.info("Recipe capture installed {}",ctx.pipeline().names());
                ctx.pipeline().remove(this);
            }
            ctx.fireChannelRead(msg);
        }
    }
    static final class Incoming extends ChannelInboundHandlerAdapter {
        final int id;
        final Parts collector = new Parts();
        byte[] digest,offers;
        final byte[] marker,cached;
        static final byte[] ANNOUNCE=announcement(new byte[32]);
        boolean updated;
        private void verify(ChannelHandlerContext ctx,byte[] data){
            byte[] actual=Store.hash(data);
            if(Arrays.equals(actual,digest) || Formats.offered(offers,actual)){
                SessionKey.mark(ctx.channel(),actual);
                LOG.info("Verified {} recipe bytes digest {}",data.length,shortHash(actual));
                CompletableFuture.runAsync(() -> STORE.save(data));
            } else LOG.warn("Recipe hash mismatch expected {} got {} bytes {}",shortHash(digest),shortHash(actual),data.length);
        }
        @Override public void channelInactive(ChannelHandlerContext ctx){
            LOG.warn("Disconnected before recipe capture, fragments {}",collector.count());
            ctx.fireChannelInactive();
        }
        Incoming(int id,byte[] digest,byte[] cached) {
            this.id=id; this.digest=digest; this.cached=cached;
            marker=reference(digest);
        }
        @Override public void channelRead(ChannelHandlerContext ctx,Object msg) throws Exception {
            if (msg instanceof ByteBuf frame && frame.isReadable() &&
                    ctx.channel().attr(Connection.f_129461_).get()==ConnectionProtocol.PLAY) {
                if(!updated && frame.readableBytes()==ANNOUNCE.length){
                    byte[] raw=ByteBufUtil.getBytes(frame);
                    int n=raw.length-32;
                    if(Arrays.equals(raw,0,n,ANNOUNCE,0,n)){
                        updated=true;digest=Arrays.copyOfRange(raw,n,raw.length);
                        LOG.info("Updated recipe digest {}",shortHash(digest));
                        frame.release();return;
                    }
                }
                if (cached!=null && frame.readableBytes()==marker.length &&
                        Arrays.equals(marker,ByteBufUtil.getBytes(frame))) {
                    frame.release();
                    ctx.pipeline().remove(this);
                    SessionKey.mark(ctx.channel(),digest);
                    LOG.info("Restored {} recipe packet bytes",cached.length);
                    long start=System.nanoTime();
                    ctx.fireChannelRead(Unpooled.wrappedBuffer(cached.clone()));
                    LOG.info("Recipe replay through client pipeline took {} ms",(System.nanoTime()-start)/1000000);
                    return;
                }
                byte[] joined = collector.accept(frame,id);
                if (joined != null) {
                    ctx.pipeline().remove(this);
                    verify(ctx,joined);
                } else if (frame.getUnsignedByte(frame.readerIndex())==id) {
                    ctx.pipeline().remove(this);
                    if (frame.readableBytes()<=Store.LIMIT) {
                        byte[] copy = ByteBufUtil.getBytes(frame);
                        verify(ctx,copy);
                    }
                }
            }
            ctx.fireChannelRead(msg);
        }
    }
}
