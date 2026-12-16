package dev.jeioptimizer.mixin;

import dev.jeioptimizer.Settings;
import mezz.jei.api.gui.buttons.IButtonState;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets="com.lhy.wcwt.compat.jei.WcwtJeiPullItemsButton$Controller",remap=false)
abstract class WcwtButtonMixin {
    @Unique private boolean optimizer$initializing;
    @Unique private boolean optimizer$pending;
    @Unique private static boolean optimizer$reported;

    @Inject(method="initState",at=@At("HEAD"))
    private void optimizer$begin(IButtonState state,CallbackInfo ci){
        optimizer$initializing=true;
        optimizer$pending=false;
    }

    // WCWT already checked menu, player, helper and pullable inputs at this point.
    // Avoid a full repository scan while JEI sorts candidate layouts.
    @Inject(method="createPreview",cancellable=true,at=@At(value="INVOKE",
        target="Lcom/lhy/wcwt/compat/jei/WcwtRecipeTransferHandler;pullToManualWorkspace(Lcom/lhy/wcwt/menu/WirelessComprehensiveWorkTerminalMenu;Ljava/lang/Object;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/world/entity/player/Player;ZLmezz/jei/api/recipe/transfer/IRecipeTransferHandlerHelper;)Lmezz/jei/api/recipe/transfer/IRecipeTransferError;"))
    private void optimizer$defer(CallbackInfoReturnable<IRecipeTransferError> ci){
        if(Settings.flag("recipewire.disabled") || Settings.flag("recipewire.noWcwt"))return;
        boolean hide=Settings.flag("recipewire.noWcwtButton");
        if(!hide && !optimizer$initializing)return;
        optimizer$pending=!hide;
        if(!optimizer$reported){
            optimizer$reported=true;
            org.slf4j.LoggerFactory.getLogger("jeioptimizer").info(hide?"WCWT pull button disabled":"WCWT preview deferred until JEI tick");
        }
        ci.setReturnValue(null);
    }

    @Inject(method="initState",at=@At("RETURN"))
    private void optimizer$finish(IButtonState state,CallbackInfo ci){
        optimizer$initializing=false;
        if(optimizer$pending){
            // JEI computes button positions before tick. Reserve the slot but block clicks.
            state.setVisible(true);
            state.setActive(false);
            optimizer$pending=false;
        }
    }
}
