package dev.jeioptimizer.mixin;

import dev.jeioptimizer.OptimizerSession;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="io.redspace.ironsspellbooks.jei.ArcaneAnvilJeiRecipe",remap=false)
abstract class ArcaneMixin {
    @Redirect(method={"getRecipeItems","lambda$getRecipeItems$3","lambda$getRecipeItems$0"},
      at=@At(value="INVOKE",target="Lio/redspace/ironsspellbooks/api/spells/ISpellContainer;createScrollContainer(Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;ILnet/minecraft/world/item/ItemStack;)Lio/redspace/ironsspellbooks/api/spells/ISpellContainer;"))
    private ISpellContainer recipewire$scroll(AbstractSpell spell,int level,ItemStack fresh){
        var c=OptimizerSession.active();
        if(c==null || !c.arcaneEnabled)return ISpellContainer.createScrollContainer(spell,level,fresh);
        var cached=(ISpellContainer)c.scrolls.get(spell,level);
        if(cached==null){
            cached=ISpellContainer.createScrollContainer(spell,level,fresh);
            if(cached!=null)c.scrolls.add(spell,level,cached);
        }else ISpellContainer.set(fresh,cached);
        return cached;
    }
}
