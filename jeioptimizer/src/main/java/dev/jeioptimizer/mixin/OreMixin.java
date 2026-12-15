package dev.jeioptimizer.mixin;
import dev.jeioptimizer.Candidates;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="sirttas.elementalcraft.api.pureore.injector.AbstractPureOreRecipeInjector",remap=false)
abstract class OreMixin {
    @Unique private Map<?,?> recipewire$source;
    @Unique private Candidates<Item,Recipe<?>> recipewire$index;
    @Unique private int recipewire$size;
    @Inject(method="init",at=@At("HEAD"))
    private void recipewire$reset(net.minecraft.world.item.crafting.RecipeManager manager,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
        recipewire$source=null;recipewire$index=null;
    }
    @Shadow public abstract boolean filter(Recipe<?> recipe,ItemStack probe);
    @Unique private boolean recipewire$active(){
        return Thread.currentThread().getName().equals("Render thread") && Candidates.enabled("noOre");
    }
    @Redirect(method="getRecipe",at=@At(value="INVOKE",target="Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<Recipe<?>> recipewire$select(Map<?,Recipe<?>> map,Item item){
        if(!recipewire$active() || map.size()<32)return map.values();
        String name=getClass().getName();
        if(!name.equals("sirttas.elementalcraft.pureore.injector.PureOreCookingRecipeInjector") &&
           !name.equals("sirttas.elementalcraft.pureore.injector.PureOreGrindingRecipeInjector"))return map.values();
        if(recipewire$source!=map || recipewire$size!=map.size()){
            recipewire$index=new Candidates<>(map.values(),Candidates::items);
            recipewire$source=map;recipewire$size=map.size();
            org.slf4j.LoggerFactory.getLogger("jeioptimizer").info("ElementalCraft indexed {} recipes for {}",map.size(),name);
        }
        return recipewire$index.select(item);
    }
    @Redirect(method="getRecipe",at=@At(value="INVOKE",target="Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;"))
    private Stream<Recipe<?>> recipewire$probe(Stream<Recipe<?>> stream,Predicate<Recipe<?>> normal,Item item){
        String name=getClass().getName();
        if(!recipewire$active() || !(name.startsWith("sirttas.elementalcraft.interaction.mekanism.injector.") ||
           name.startsWith("sirttas.elementalcraft.interaction.ie.injector.")))return stream.filter(normal);
        ItemStack probe=new ItemStack(item);
        return stream.filter(r->filter(r,probe));
    }
}
