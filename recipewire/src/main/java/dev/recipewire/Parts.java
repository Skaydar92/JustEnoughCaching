package dev.recipewire;

import io.netty.buffer.*;
import io.netty.channel.*;
import io.netty.util.concurrent.PromiseCombiner;
import java.util.ArrayList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;

// Mirror Forge 47.x VanillaPacketSplitter. First fragment includes the packet ID.
final class Parts {
    static final int SIZE=1048576-6;
    static final byte[] PREFIX=prefix();
    private static byte[] prefix(){
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try { return RecipeWire.encode(new ClientboundCustomPayloadPacket(new ResourceLocation("forge","split"),buf)); }
        finally { buf.release(); }
    }
    static void send(ChannelHandlerContext ctx,byte[] data,ChannelPromise promise){
        var writes=new PromiseCombiner(ctx.executor());
        for(int pos=0;pos<data.length;){
            int count=Math.min(SIZE+(pos==0?1:0),data.length-pos);
            int state=pos==0?1:pos+count==data.length?2:0;
            ByteBuf head=Unpooled.buffer(PREFIX.length+1).writeBytes(PREFIX).writeByte(state);
            writes.add(ctx.write(Unpooled.wrappedBuffer(head,Unpooled.wrappedBuffer(data,pos,count).asReadOnly())));
            pos+=count;
        }
        writes.finish(promise.unvoid());
    }
    private final ArrayList<byte[]> fragments=new ArrayList<>();
    private int length;
    int count(){return fragments.size();}
    private void reset(){ fragments.clear(); length=0; }
    byte[] accept(ByteBuf b,int id){
        int offset=b.readerIndex();
        int n=b.readableBytes()-PREFIX.length-1;
        if(n<=0 || n>SIZE+1) return null;
        for(byte v:PREFIX) if(b.getByte(offset++)!=v) return null;
        int state=b.getUnsignedByte(offset++);
        if(state==1){
            reset();
            if(b.getUnsignedByte(offset)!=id) return null;
        } else if(length==0) return null;
        if(state>2 || length+n>Store.LIMIT || fragments.size()>=256){reset();return null;}
        fragments.add(ByteBufUtil.getBytes(b,offset,n,true));
        length+=n;
        if(state!=0 || dev.recipewire.Settings.flag("recipewire.traceParts")) RecipeWire.LOG.info("Recipe fragment {} state {} total {} bytes",count(),state,length);
        if(state!=2)return null;
        byte[] all=new byte[length];
        int i=0;
        for(byte[] part:fragments){System.arraycopy(part,0,all,i,part.length);i+=part.length;}
        reset();
        return all;
    }
}
