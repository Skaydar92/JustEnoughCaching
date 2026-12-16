package dev.jeicache;

import java.util.*;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.library.ingredients.RecipeIngredientSupplier;
import mezz.jei.library.ingredients.RecipeIngredientSupplier.FocusLink;
import mezz.jei.library.plugins.vanilla.anvil.AnvilRecipe;
import mezz.jei.library.util.IngredientSupplierHelper;
import net.minecraft.world.item.ItemStack;
import static mezz.jei.api.recipe.RecipeIngredientRole.*;

// JEI 15.75.0.244 links all three slots when each holds exactly one item.
// Keep the original builder for variable lists, custom categories and partial role sets.
final class AnvilSuppliers {
    private int tested,fast,eligible;
    private boolean disabled;
    void reset(){tested=fast=eligible=0;disabled=Settings.flag("recipewire.noAnvilSuppliers");}
    void report(){
        if(tested>0 || fast>0)org.slf4j.LoggerFactory.getLogger("jeicache")
            .info("Anvil supplier checks {}, direct registrations {}",tested,fast);
    }
    static RecipeIngredientSupplier build(ITypedIngredient<?> a,ITypedIngredient<?> b,ITypedIngredient<?> result){
        var roles=new EnumMap<RecipeIngredientRole,List<ITypedIngredient<?>>>(RecipeIngredientRole.class);
        roles.put(INPUT,List.of(a,b));
        roles.put(OUTPUT,List.of(result));
        var slots=List.of(new FocusLink.Slot(INPUT,List.of(a)),new FocusLink.Slot(INPUT,List.of(b)),
                          new FocusLink.Slot(OUTPUT,List.of(result)));
        return new RecipeIngredientSupplier(roles,List.of(new FocusLink(slots)));
    }
    private static ITypedIngredient<?> typed(IIngredientManager manager,ItemStack stack){
        if(stack.m_41619_())return null;
        return manager.createTypedIngredient(VanillaTypes.ITEM_STACK,stack).orElse(null);
    }
    private static boolean same(List<ITypedIngredient<?>> a,List<ITypedIngredient<?>> b){
        if(a.size()!=b.size())return false;
        for(int i=0;i<a.size();i++){
            var x=a.get(i);var y=b.get(i);
            if(x.getType()!=y.getType() || !(x.getIngredient() instanceof ItemStack l)
                || !(y.getIngredient() instanceof ItemStack r) || !ItemStack.m_41728_(l,r))return false;
        }
        return true;
    }
    private static boolean matches(RecipeIngredientSupplier a,RecipeIngredientSupplier b){
        for(var role:SupplierCache.ROLES)if(!same(a.getIngredients(role),b.getIngredients(role)))return false;
        if(b.getFocusLinks().size()!=1)return false;
        var left=a.getFocusLinks().get(0).slots();
        var right=b.getFocusLinks().get(0).slots();
        if(left.size()!=right.size())return false;
        for(int i=0;i<left.size();i++)
            if(left.get(i).role()!=right.get(i).role() || !same(left.get(i).ingredients(),right.get(i).ingredients()))return false;
        return true;
    }
    <T> RecipeIngredientSupplier resolve(T recipe,IRecipeCategory<T> category,IIngredientManager manager,Set<RecipeIngredientRole> roles){
        if(disabled || recipe.getClass()!=AnvilRecipe.class ||
           !category.getClass().getName().equals("mezz.jei.library.plugins.vanilla.anvil.AnvilRecipeCategory")
           || !roles.contains(INPUT) || !roles.contains(OUTPUT))return null;
        var row=(AnvilRecipe)recipe;
        if(row.getLeftInputs().size()!=1 || row.getRightInputs().size()!=1 || row.getOutputs().size()!=1 ||
            !category.isHandled(recipe))return null;
        var a=typed(manager,row.getLeftInputs().get(0));
        var b=typed(manager,row.getRightInputs().get(0));
        var out=typed(manager,row.getOutputs().get(0));
        if(a==null || b==null || out==null)return null;
        var candidate=build(a,b,out);
        if(++eligible<=32 || (eligible&1023)==0){
            var original=IngredientSupplierHelper.getIngredientSupplier(recipe,category,manager,roles);
            tested++;
            if(original==null || !matches(candidate,original)){
                disabled=true;
                org.slf4j.LoggerFactory.getLogger("jeicache").warn("Anvil supplier mismatch, using JEI builder");
            }
            return original;
        }
        fast++;return candidate;
    }
}
