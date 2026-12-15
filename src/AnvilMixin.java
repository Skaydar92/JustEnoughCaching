package dev.recipewire.mixin;
import java.util.*;
import java.util.stream.Stream;
import dev.recipewire.WarmCache;
import mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="mezz.jei.library.plugins.vanilla.anvil.AnvilRecipeMaker",remap=false)
abstract class AnvilMixin {
    @Shadow private Stream<IJeiAnvilRecipe> getBookEnchantmentRecipes(List<?> data,ItemStack item){throw new AssertionError();}
    @Redirect(method="lambda$getBookEnchantmentRecipes$0",at=@At(value="INVOKE",
        target="Lmezz/jei/library/plugins/vanilla/anvil/AnvilRecipeMaker;getBookEnchantmentRecipes(Ljava/util/List;Lnet/minecraft/world/item/ItemStack;)Ljava/util/stream/Stream;"))
    private Stream<IJeiAnvilRecipe> recipewire$books(@Coerce Object maker,List<?> data,ItemStack item){
        var c=WarmCache.active();
        return c==null?getBookEnchantmentRecipes(data,item):c.anvil(item,()->getBookEnchantmentRecipes(data,item));
    }
}
