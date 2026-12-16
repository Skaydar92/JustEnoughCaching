package dev.jeioptimizer.mixin;

import java.util.List;
import appeng.api.stacks.AEItemKey;
import dev.jeioptimizer.PreviewIndex;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.lhy.wcwt.pull.WcwtStackMatching",remap=false)
abstract class WcwtMatchMixin {
    @Shadow public static boolean matchesItemKey(AEItemKey key,List<ItemStack> stacks,Ingredient ingredient){throw new AssertionError();}
    @Shadow public static boolean requiresExactItemKeyMatch(List<ItemStack> stacks){throw new AssertionError();}

    @SuppressWarnings("unchecked")
    @Redirect(method={"reserveClientRepoStoredIngredient","hasClientRepoCraftableIngredient"},at=@At(value="INVOKE",
        target="Lcom/lhy/wcwt/pull/WcwtStackMatching;matchesItemKey(Lappeng/api/stacks/AEItemKey;Ljava/util/List;Lnet/minecraft/world/item/crafting/Ingredient;)Z"))
    private static boolean optimizer$match(AEItemKey key,List<ItemStack> stacks,Ingredient ingredient){
        if(!(stacks instanceof PreviewIndex<?,?,?>))return matchesItemKey(key,stacks,ingredient);
        if(key==null)return false;
        var index=(PreviewIndex<ItemStack,AEItemKey,Item>)stacks;
        if(!index.ready() && !index.prepare(AEItemKey::of,
                stack->stack.m_41619_()?null:stack.m_41720_(),WcwtMatchMixin::requiresExactItemKeyMatch))
            return matchesItemKey(key,stacks,ingredient);
        if(index.containsKey(key))return true;
        if(index.exactOnly())return false;
        return (ingredient!=null && key.matches(ingredient)) || index.containsItem(key.getItem());
    }
}
