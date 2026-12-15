package dev.recipewire.mixin;
import java.util.Set;
import dev.recipewire.WarmCache;
import mezz.jei.common.config.IIngredientFilterConfig;
import mezz.jei.gui.ingredients.IListElementInfo;
import mezz.jei.api.runtime.IIngredientManager;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="mezz.jei.gui.ingredients.ListElementInfo",remap=false)
abstract class TipMixin {
    @Unique private WarmCache.Tip recipewire$pending;
    @Inject(method="getTooltipStrings",at=@At("HEAD"),cancellable=true)
    private void recipewire$load(IIngredientFilterConfig config,IIngredientManager manager,CallbackInfoReturnable<Set<String>> cir){
        var cache=WarmCache.active();
        if(cache==null)return;
        var info=(IListElementInfo<?>)(Object)this;
        var key=cache.tip(info.getTypedIngredient().getIngredient(),info.getNames(),info.getModNames(),config.getSearchAdvancedTooltips());
        if(key==null)return;
        var found=cache.lookup(key);
        if(found!=null)cir.setReturnValue(found);
        else recipewire$pending=key;
    }
    @Inject(method="getTooltipStrings",at=@At("RETURN"))
    private void recipewire$save(IIngredientFilterConfig config,IIngredientManager manager,CallbackInfoReturnable<Set<String>> cir){
        var key=recipewire$pending;
        recipewire$pending=null;
        if(key!=null && WarmCache.active()!=null)WarmCache.active().remember(key,cir.getReturnValue());
    }
}
