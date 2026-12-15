package dev.recipewire;

import io.netty.channel.Channel;
import io.netty.util.AttributeKey;
import java.util.HexFormat;

public record SessionKey(String endpoint,String recipes,String registries,java.util.Map<String,String> config,long resources){
    private static final AttributeKey<java.util.UUID> PROFILE=AttributeKey.valueOf("recipewire.profile");
    static void profile(Channel ch,java.util.UUID uuid){ch.attr(PROFILE).set(uuid);}
    static String endpoint(Channel ch){
        var id=ch.attr(PROFILE).get();
        return id==null?null:ch.remoteAddress().toString()+"|"+id;
    }
    private static final AttributeKey<String> HASH=AttributeKey.valueOf("recipewire.verifiedDigest");
    public static void mark(Channel ch,byte[] sha){
        if(sha.length==32)ch.attr(HASH).set(HexFormat.of().formatHex(sha));
    }
    public static String consume(Channel ch){return ch.attr(HASH).getAndSet(null);}
}
