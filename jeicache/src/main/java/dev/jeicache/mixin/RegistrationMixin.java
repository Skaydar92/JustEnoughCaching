package dev.jeicache.mixin;

import java.util.List;
import java.util.Set;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.library.ingredients.RecipeIngredientSupplier;
import mezz.jei.library.util.IngredientSupplierHelper;
import dev.jeicache.WarmCache;
import mezz.jei.api.recipe.RecipeType;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.slf4j.LoggerFactory;

// Measure batches without touching any recipe, world or plugin state.
@Pseudo
@Mixin(targets="mezz.jei.library.recipes.RecipeManagerInternal",remap=false)
abstract class RegistrationMixin {
    @Redirect(method="addRecipe",at=@At(value="INVOKE",target="Lmezz/jei/library/util/IngredientSupplierHelper;getIngredientSupplier(Ljava/lang/Object;Lmezz/jei/api/recipe/category/IRecipeCategory;Lmezz/jei/api/runtime/IIngredientManager;Ljava/util/Set;)Lmezz/jei/library/ingredients/RecipeIngredientSupplier;"))
    private <T> RecipeIngredientSupplier recipewire$ingredients(T recipe,IRecipeCategory<T> category,IIngredientManager manager,Set<RecipeIngredientRole> roles){
        var c=WarmCache.active();
        if(c==null)return IngredientSupplierHelper.getIngredientSupplier(recipe,category,manager,roles);
        return c.suppliers.resolve(recipe,category,manager,roles);
    }
    @Unique private long recipewire$batchStart;
    @Inject(method="addRecipes(Lmezz/jei/api/recipe/RecipeType;Ljava/util/List;)V",at=@At("HEAD"))
    private void recipewire$begin(RecipeType<?> type,List<?> recipes,CallbackInfo ci){
        recipewire$batchStart=System.nanoTime();
    }
    @Inject(method="addRecipes(Lmezz/jei/api/recipe/RecipeType;Ljava/util/List;)V",at=@At("RETURN"))
    private void recipewire$end(RecipeType<?> type,List<?> recipes,CallbackInfo ci){
        long ns=System.nanoTime()-recipewire$batchStart;
        long ms=ns/1000000;
        var active=WarmCache.active();
        if(active!=null && recipewire$batchStart!=0)active.batch(type.getUid().toString(),recipes.size(),ns);
        if(ms>=100 && recipewire$batchStart!=0 && !dev.jeicache.Settings.flag("recipewire.disabled"))
            LoggerFactory.getLogger("jeicache").info("JEI registration {} count {} took {} ms",type,recipes.size(),ms);
    }
}
