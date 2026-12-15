package dev.jeicache;

import io.netty.channel.Channel;
import io.netty.util.AttributeKey;
import java.util.HexFormat;

public record SessionKey(String endpoint,String recipes,String registries,java.util.Map<String,String> config,long resources){
    private static final AttributeKey<java.util.UUID> PROFILE=AttributeKey.valueOf("recipewire.profile");
    static String endpoint(Channel ch){
        var id=ch.attr(PROFILE).get();
        return id==null?null:ch.remoteAddress().toString()+"|"+id;
    }
    private static final AttributeKey<String> HASH=AttributeKey.valueOf("recipewire.verifiedDigest");
    public static String consume(Channel ch){return ch.attr(HASH).getAndSet(null);}
}
