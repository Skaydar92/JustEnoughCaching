package dev.recipewire.mixin;
import java.util.stream.Stream;
import dev.recipewire.WarmCache;
import mezz.jei.api.recipe.vanilla.IJeiGrindstoneRecipe;
import mezz.jei.common.platform.IPlatformRecipeHelper;
import net.minecraft.world.inventory.GrindstoneMenu;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="mezz.jei.library.plugins.vanilla.grindstone.GrindstoneRecipeMaker",remap=false)
abstract class GrindMixin {
    @Shadow private static Stream<IJeiGrindstoneRecipe> getDisenchantRecipes(IPlatformRecipeHelper h,GrindstoneMenu menu){throw new AssertionError();}
    @Redirect(method="getGrindstoneRecipes(Lmezz/jei/api/runtime/IIngredientManager;Lmezz/jei/common/platform/IPlatformRecipeHelper;Lnet/minecraft/world/inventory/GrindstoneMenu;)Ljava/util/List;",
        at=@At(value="INVOKE",target="Lmezz/jei/library/plugins/vanilla/grindstone/GrindstoneRecipeMaker;getDisenchantRecipes(Lmezz/jei/common/platform/IPlatformRecipeHelper;Lnet/minecraft/world/inventory/GrindstoneMenu;)Ljava/util/stream/Stream;"))
    private static Stream<IJeiGrindstoneRecipe> recipewire$disenchant(IPlatformRecipeHelper h,GrindstoneMenu menu){
        var c=WarmCache.active();
        return c==null?getDisenchantRecipes(h,menu):c.grind(()->getDisenchantRecipes(h,menu));
    }
}
