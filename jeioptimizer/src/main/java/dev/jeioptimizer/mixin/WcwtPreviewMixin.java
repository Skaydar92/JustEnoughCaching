package dev.jeioptimizer.mixin;

import java.util.List;
import dev.jeioptimizer.PreviewIndex;
import dev.jeioptimizer.Settings;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.lhy.wcwt.compat.jei.WcwtPullRecipeTransfer",remap=false)
abstract class WcwtPreviewMixin {
    @ModifyArg(method="computePreviewFlags",index=1,at=@At(value="INVOKE",
        target="Lcom/lhy/wcwt/pull/WcwtStackMatching;reserveClientRepoStoredIngredient(Lappeng/menu/me/common/MEStorageMenu;Ljava/util/List;Lnet/minecraft/world/item/crafting/Ingredient;Lit/unimi/dsi/fastutil/objects/Object2LongOpenHashMap;J)J"))
    private static List<ItemStack> optimizer$stored(List<ItemStack> list){return optimizer$view(list);}

    @ModifyArg(method="computePreviewFlags",index=1,at=@At(value="INVOKE",
        target="Lcom/lhy/wcwt/pull/WcwtStackMatching;hasClientRepoCraftableIngredient(Lappeng/menu/me/common/MEStorageMenu;Ljava/util/List;Lnet/minecraft/world/item/crafting/Ingredient;)Z"))
    private static List<ItemStack> optimizer$craftable(List<ItemStack> list){return optimizer$view(list);}

    @Unique private static List<ItemStack> optimizer$view(List<ItemStack> list){
        if(list==null || list.isEmpty() || Settings.flag("recipewire.disabled") || Settings.flag("recipewire.noWcwt"))return list;
        return new PreviewIndex<>(list);
    }
}
