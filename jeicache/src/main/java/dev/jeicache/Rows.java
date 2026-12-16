package dev.jeicache;

import io.netty.buffer.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.recipe.vanilla.*;
import mezz.jei.library.plugins.vanilla.anvil.AnvilRecipe;
import mezz.jei.library.plugins.vanilla.grindstone.GrindstoneRecipe;

// Stored as bytes. No plugin, stack, menu, level, player or registry objects in the snapshots.
public final class Rows {
    private Rows(){}
    // One slot per column. Mark a literal as reusable only once a repeat
    // occurs. Unique stacks avoid a defensive copy on decode.
    static final class Column {
        private CompoundTag last;
        private int marker;
        private int size;
        void writeTag(FriendlyByteBuf b,CompoundTag tag){
            if(tag.equals(last)){
                b.setByte(marker,3);
                b.writeByte(2);
            }else{
                marker=b.writerIndex();
                b.writeByte(1);
                b.m_130079_(tag);
                last=tag;
            }
        }
        CompoundTag readTag(FriendlyByteBuf b,int[] budget){
            int code=b.readUnsignedByte();
            if(code==0)return null;
            if(code==2){
                if(last==null || size>budget[0])throw new IllegalArgumentException("Invalid stack repeat");
                budget[0]-=size;
                return last.m_6426_();
            }
            if(code!=1 && code!=3)throw new IllegalArgumentException("Invalid stack marker");
            int start=b.readerIndex();
            var tag=Objects.requireNonNull(b.m_130260_());
            size=b.readerIndex()-start;
            last=code==3?tag:null;
            return code==3?tag.m_6426_():tag;
        }
        void writeList(FriendlyByteBuf b,List<ItemStack> stacks){
            b.writeInt(stacks.size());
            for(var stack:stacks){
                if(stack.m_41619_()){b.writeByte(0);continue;}
                if(stack.m_41613_()>127)throw new IllegalArgumentException("Stack cannot round trip Count");
                writeTag(b,stack.m_41739_(new CompoundTag()));
            }
        }
        List<ItemStack> readList(FriendlyByteBuf b,int[] budget){
            int n=b.readInt();if(n<0 || n>b.readableBytes())throw new IllegalArgumentException();
            if(n==0)return new ArrayList<>(0);
            List<ItemStack> out=new ArrayList<>(n);
            for(int i=0;i<n;i++){
                var tag=readTag(b,budget);
                if(tag==null){out.add(ItemStack.f_41583_);continue;}
                var stack=ItemStack.m_41712_(tag);
                if(stack.m_41619_())throw new IllegalStateException("Item unavailable");
                out.add(stack);
            }
            return out;
        }
    }
    static byte[] encode(List<?> entries,boolean grind){
        var b=new FriendlyByteBuf(Unpooled.buffer(256,grind?67108864:4194304));
        try{
            Column left=new Column(),right=new Column(),result=new Column();
            b.writeInt(entries.size());
            for(Object entry:entries){
                ResourceLocation uid;
                if(grind){
                    if(entry.getClass()!=GrindstoneRecipe.class)throw new IllegalArgumentException();
                    var g=(IJeiGrindstoneRecipe)entry;
                    left.writeList(b,g.getTopInputs());right.writeList(b,g.getBottomInputs());result.writeList(b,g.getOutputs());uid=g.getUid();
                }else{
                    if(entry.getClass()!=AnvilRecipe.class)throw new IllegalArgumentException();
                    var a=(IJeiAnvilRecipe)entry;
                    left.writeList(b,a.getLeftInputs());right.writeList(b,a.getRightInputs());result.writeList(b,a.getOutputs());uid=a.getUid();
                }
                b.writeBoolean(uid!=null);
                if(uid!=null)b.m_130085_(uid);
            }
            return ByteBufUtil.getBytes(b);
        }finally{b.release();}
    }
    static <T> List<T> decode(byte[] saved,Class<T> kind){
        var b=new FriendlyByteBuf(Unpooled.wrappedBuffer(saved));
        try{
            int n=b.readInt();if(n<0 || n>saved.length)throw new IllegalArgumentException();
            Column left=new Column(),right=new Column(),result=new Column();
            int[] budget={kind==IJeiAnvilRecipe.class?4194304:67108864};
            List<T> entries=new ArrayList<>(n);
            for(int i=0;i<n;i++){
                var a=left.readList(b,budget);var c=right.readList(b,budget);var out=result.readList(b,budget);
                ResourceLocation id=b.readBoolean()?b.m_130281_():null;
                // JEI 15.75.0.244 creates disenchantment rows with lazy XP (-1,-1).
                entries.add(kind.cast(kind==IJeiAnvilRecipe.class?
                    new AnvilRecipe(a,c,out,id):new GrindstoneRecipe(a,c,out,-1,-1,id)));
            }
            if(b.isReadable())throw new IllegalArgumentException("Trailing data");
            return entries;
        }finally{b.release();}
    }
}
