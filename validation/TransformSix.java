import java.util.*;
import java.net.*;
import java.io.*;
import net.minecraft.launchwrapper.*;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;
public class TransformSix {
 public static void main(String[] args)throws Exception{
    var cp=System.getProperty("java.class.path").split(":");
    URL[] urls=new URL[cp.length];for(int i=0;i<cp.length;i++)urls[i]=new File(cp[i]).toURI().toURL();
    Launch.classLoader=new LaunchClassLoader(urls); Launch.blackboard=new HashMap<>();
    Launch.classLoader.addClassLoaderExclusion("org.spongepowered.");
    Launch.classLoader.addClassLoaderExclusion("org.objectweb.asm.");
    Launch.classLoader.addClassLoaderExclusion("dev.recipewire.transform.");
    MixinBootstrap.init();
    String mode=System.getProperty("jec.benchmark");
    Mixins.addConfiguration("jecbench.mixins.json");
    MixinEnvironment.getDefaultEnvironment().setSide(MixinEnvironment.Side.CLIENT);
    if(args.length>0) Mixins.addConfiguration("wcwt-test.json");
    else { Mixins.addConfiguration("jeicache.mixins.json");Mixins.addConfiguration("jeioptimizer.mixins.json"); }
    var go=MixinEnvironment.class.getDeclaredMethod("gotoPhase",MixinEnvironment.Phase.class);
    go.setAccessible(true);go.invoke(null,MixinEnvironment.Phase.DEFAULT);
    var env=MixinEnvironment.getCurrentEnvironment();
    var t=(IMixinTransformer)env.getActiveTransformer();
    for(String name:args.length>0?List.of("com.lhy.wcwt.compat.jei.WcwtJeiPullItemsButton$Controller","com.lhy.wcwt.pull.WcwtStackMatching","com.lhy.wcwt.compat.jei.WcwtPullRecipeTransfer"):List.of("com.gregtechceu.gtceu.api.gui.widget.PatternPreviewWidget","com.simibubi.create.compat.jei.category.SpoutCategory","io.redspace.ironsspellbooks.jei.ArcaneAnvilJeiRecipe","jeresources.util.LootTableHelper","sirttas.elementalcraft.api.pureore.injector.AbstractPureOreRecipeInjector","com.simibubi.create.compat.jei.CreateJEI$CategoryBuilder","gui.ingredients.ListElementInfo","library.plugins.vanilla.grindstone.GrindstoneRecipeMaker","library.recipes.RecipeManagerInternal","library.plugins.vanilla.anvil.AnvilRecipeMaker","forge.startup.StartEventObserver","common.search.LuceneSearchStorage","library.startup.JeiStarter","library.load.PluginCaller","com.gregtechceu.gtceu.integration.jei.GTJEIPlugin")){
       String cls=name.startsWith("io.redspace.")||name.startsWith("jeresources.")||name.startsWith("sirttas.")||name.startsWith("com.")?name:"mezz.jei."+name;
       var bytes=TransformSix.class.getResourceAsStream("/"+cls.replace('.','/')+".class").readAllBytes();
       var result=t.transformClass(env,cls,bytes);
       ClassNode n=new ClassNode();new ClassReader(result).accept(n,0);
       boolean found=false;int hooks=0;boolean direct=false; int timers=0;
       for(var m:n.methods){
         for(var v:m.instructions)if(v instanceof MethodInsnNode c && c.name.contains("jec$"))timers++;
         if((m.name.contains("recipewire")||m.name.contains("optimizer")))found=true;
         for(var v:m.instructions)if(v instanceof MethodInsnNode c && ((c.name.contains("recipewire")||c.name.contains("optimizer"))||c.owner.equals("dev/jeioptimizer/StartupPlan")) && !(m.name.contains("recipewire")||m.name.contains("optimizer"))){hooks++;System.out.println("HOOK "+m.name+" > "+c.name);}
         for(var v:m.instructions)if(v instanceof InvokeDynamicInsnNode call)for(Object arg:call.bsmArgs)if(arg instanceof Handle h && h.getName().equals("consumeRecipes")){
            if(!h.getOwner().equals(n.name))throw new AssertionError(h);
            direct=true;
         }
         new Analyzer<>(new BasicVerifier()).analyze(n.name,m);
       }
       int expected=mode.equals("off")?0:cls.endsWith("GTJEIPlugin")?12:cls.endsWith("PluginCaller")?1:cls.endsWith("JeiStarter")||cls.endsWith("LuceneSearchStorage")?2:0;
       if(timers<expected || (expected==0 && timers>0))throw new AssertionError(cls+" timers "+timers);
       System.out.println("CHECK "+mode+" "+cls+" timers "+timers+" hooks "+hooks);
       if(args.length>0 && hooks!=(cls.endsWith("$Controller")?3:2))throw new AssertionError(cls+" hooks "+hooks);
       if(cls.endsWith("PatternPreviewWidget")){
           if(hooks!=5)throw new AssertionError("GT preview hooks "+hooks);
           continue;
       }
       if(mode.equals("baseline")){
           if(found || hooks!=0)throw new AssertionError(cls);
           continue;
       }
       if(cls.endsWith("GTJEIPlugin") || cls.endsWith("JeiStarter") || cls.endsWith("PluginCaller"))continue;
       if((cls.endsWith("SpoutCategory"))&&!direct)throw new AssertionError("Missing original generator reference");
       System.out.println("APPLIED "+cls+" "+found);
       if((cls.endsWith("SpoutCategory") && hooks!=4)||(cls.endsWith("ArcaneAnvilJeiRecipe") && hooks!=5))throw new AssertionError(hooks);if(cls.startsWith("jeresources.") && hooks!=2)throw new AssertionError(hooks);if(!found || hooks==0)throw new AssertionError(cls);
    }
 }
}
