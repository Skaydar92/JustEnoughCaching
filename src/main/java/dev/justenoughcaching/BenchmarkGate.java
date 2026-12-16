package dev.justenoughcaching;
import java.util.*;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.*;

public final class BenchmarkGate implements IMixinConfigPlugin {
    public void onLoad(String name){}
    public String getRefMapperConfig(){return null;}
    public boolean shouldApplyMixin(String target,String mixin){
        String mode=System.getProperty("jec.benchmark","off");
        if(mixin.endsWith(".PatternDropsMixin"))return true;
        if(mixin.startsWith("dev.jeioptimizer.mixin.Wcwt"))return !mode.equals("baseline") && wcwtAvailable();
        return mixin.startsWith("dev.justenoughcaching.mixin.") ?
            mode.equals("baseline") || mode.equals("enabled") : !mode.equals("baseline");
    }
    public void acceptTargets(Set<String> mine,Set<String> other){}
    public List<String> getMixins(){return null;}
    public void preApply(String n,ClassNode c,String m,IMixinInfo i){}
    public void postApply(String n,ClassNode c,String m,IMixinInfo i){}
    static boolean supported(String wcwt,String ae){
        return "1.20.1.12".equals(wcwt) && "15.4.12".equals(ae);
    }
    private static boolean wcwtAvailable(){
        try{
            var list=net.minecraftforge.fml.loading.LoadingModList.get();
            if(list==null)return false;
            String wcwt=null,ae=null;
            for(var mod:list.getMods()){
                if("wcwt".equals(mod.getModId()))wcwt=mod.getVersion().toString();
                if("ae2".equals(mod.getModId()))ae=mod.getVersion().toString();
            }
            return supported(wcwt,ae);
        }catch(RuntimeException | LinkageError unavailable){return false;}
    }
}
