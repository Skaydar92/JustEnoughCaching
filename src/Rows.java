package dev.recipewire;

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

// Local RAM only. No plugin, stack, menu, level, player or registry objects in the snapshots.
public final class Rows {
    private Rows(){}
    private static void write(FriendlyByteBuf b,ItemStack stack){
        if(stack.m_41619_()){b.writeBoolean(false);return;}
        if(stack.m_41613_()>127)throw new IllegalArgumentException("Stack cannot round trip Count");
        b.writeBoolean(true);
        b.m_130079_(stack.m_41739_(new CompoundTag()));
    }
    private static ItemStack read(FriendlyByteBuf b){
        if(!b.readBoolean())return ItemStack.f_41583_;
        CompoundTag tag=Objects.requireNonNull(b.m_130260_());
        ItemStack stack=ItemStack.m_41712_(tag);
        if(stack.m_41619_())throw new IllegalStateException("Item unavailable");
        return stack;
    }
    private static void writeList(FriendlyByteBuf b,List<ItemStack> stacks){
        b.writeInt(stacks.size());for(ItemStack s:stacks)write(b,s);
    }
    private static List<ItemStack> readList(FriendlyByteBuf b){
        int n=b.readInt();if(n<0 || n>b.readableBytes())throw new IllegalArgumentException();
        List<ItemStack> out=new ArrayList<>(n);
        for(int i=0;i<n;i++)out.add(read(b));
        return out;
    }
    static byte[] encode(List<?> entries,boolean grind){
        var b=new FriendlyByteBuf(Unpooled.buffer(256,grind?67108864:4194304));
        try{
            b.writeInt(entries.size());
            for(Object entry:entries){
                ResourceLocation uid;
                if(grind){
                    if(entry.getClass()!=GrindstoneRecipe.class)throw new IllegalArgumentException();
                    var g=(IJeiGrindstoneRecipe)entry;
                    writeList(b,g.getTopInputs());writeList(b,g.getBottomInputs());writeList(b,g.getOutputs());uid=g.getUid();
                }else{
                    if(entry.getClass()!=AnvilRecipe.class)throw new IllegalArgumentException();
                    var a=(IJeiAnvilRecipe)entry;
                    writeList(b,a.getLeftInputs());writeList(b,a.getRightInputs());writeList(b,a.getOutputs());uid=a.getUid();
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
            List<T> entries=new ArrayList<>(n);
            for(int i=0;i<n;i++){
                var a=readList(b);var c=readList(b);var out=readList(b);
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
