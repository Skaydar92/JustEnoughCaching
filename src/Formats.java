package dev.recipewire;

import java.util.Arrays;
import java.util.function.Supplier;

// ModernFix Forge 5.28.9 chooses the ingredient representation on the sending thread.
final class Formats {
    static ThreadLocal<?> detect(){
        try {
            Class<?> type=Class.forName("org.embeddedt.modernfix.forge.packet.PacketHandler");
            return (ThreadLocal<?>)type.getField("CLIENT_HAS_SMART_INGREDIENT_SYNC").get(null);
        } catch(ClassNotFoundException absent){return null;}
        catch(ReflectiveOperationException | LinkageError | RuntimeException e){
            RecipeWire.LOG.warn("Cannot inspect ModernFix sync mode",e);return null;
        }
    }
    static boolean offered(byte[] offer, byte[] digest){
        if(offer==null || digest.length!=32 || (offer.length!=32 && offer.length!=64))return false;
        return Arrays.equals(offer,0,32,digest,0,32) ||
            (offer.length==64 && Arrays.equals(offer,32,64,digest,0,32));
    }
    // Build the optional variant on the first actual smart send. Never set another mod's flag.
    static synchronized RecipeWire.Snapshot smart(RecipeWire.Snapshot base,Supplier<byte[]> encode){
        if(base!=RecipeWire.active)return null;
        if(RecipeWire.enhanced==null){
            byte[] data=encode.get();
            RecipeWire.enhanced=new RecipeWire.Snapshot(base.recipes(),data,Store.hash(data));
            RecipeWire.LOG.info("ModernFix variant ready, {} bytes",data.length);
        }
        return RecipeWire.enhanced;
    }
}
