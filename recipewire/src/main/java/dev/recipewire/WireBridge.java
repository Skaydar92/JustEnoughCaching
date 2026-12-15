package dev.recipewire;
import io.netty.channel.Channel;
import io.netty.util.AttributeKey;
import java.util.HexFormat;

// Optional client consumers read these two channel-local attributes.
public final class WireBridge {
    private WireBridge(){}
    public static void profile(Channel ch,java.util.UUID uuid){
        ch.attr(AttributeKey.<java.util.UUID>valueOf("recipewire.profile")).set(uuid);
    }
    public static void mark(Channel ch,byte[] sha){
        if(sha.length==32)ch.attr(AttributeKey.<String>valueOf("recipewire.verifiedDigest")).set(HexFormat.of().formatHex(sha));
    }
}
