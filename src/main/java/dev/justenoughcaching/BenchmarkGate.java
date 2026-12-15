package dev.justenoughcaching;
import java.util.*;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.*;

public final class BenchmarkGate implements IMixinConfigPlugin {
    public void onLoad(String name){}
    public String getRefMapperConfig(){return null;}
    public boolean shouldApplyMixin(String target,String mixin){
        String mode=System.getProperty("jec.benchmark","off");
        return mixin.startsWith("dev.justenoughcaching.mixin.") ?
            mode.equals("baseline") || mode.equals("enabled") : !mode.equals("baseline");
    }
    public void acceptTargets(Set<String> mine,Set<String> other){}
    public List<String> getMixins(){return null;}
    public void preApply(String n,ClassNode c,String m,IMixinInfo i){}
    public void postApply(String n,ClassNode c,String m,IMixinInfo i){}
}
