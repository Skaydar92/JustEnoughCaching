package dev.recipewire.mixin;

import dev.recipewire.WarmCache;
import java.lang.ref.WeakReference;
import net.minecraft.network.Connection;
import net.minecraft.core.RegistryAccess;
import net.minecraftforge.event.TagsUpdatedEvent;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="mezz.jei.forge.startup.StartEventObserver",remap=false)
abstract class JoinMixin {
    @Shadow private static Connection getCurrentConnection(){throw new AssertionError();}
    @Unique private WeakReference<net.minecraft.world.item.crafting.RecipeManager> recipewire$recipes;
    @Inject(method="onRecipesUpdatedEvent",at=@At("HEAD"))
    private void recipewire$updated(net.minecraftforge.client.event.RecipesUpdatedEvent event,CallbackInfo ci){
        recipewire$recipes=new WeakReference<>(event.getRecipeManager());
        var link=getCurrentConnection();
        if(link!=null)dev.recipewire.JerOverlap.onRecipes(link.channel());
    }
    @Unique private WeakReference<RegistryAccess> recipewire$tags;
    @Unique private WeakReference<Connection> recipewire$link;
    @Inject(method="onTagsUpdatedEvent",at=@At("HEAD"))
    private void recipewire$tagsReady(TagsUpdatedEvent event,CallbackInfo ci){
        if(event.getUpdateCause()==TagsUpdatedEvent.UpdateCause.CLIENT_PACKET_RECEIVED){
            recipewire$tags=new WeakReference<>(event.getRegistryAccess());
            recipewire$link=new WeakReference<>(getCurrentConnection());
        }
    }
    @Inject(method="startIfReady()V",at=@At(value="INVOKE",
        target="Lmezz/jei/forge/startup/StartEventObserver;transitionState(Lmezz/jei/forge/startup/StartEventObserver$State;)V"))
    private void recipewire$open(CallbackInfo ci){
        Connection c=getCurrentConnection();
        if(c!=null && recipewire$link!=null && c==recipewire$link.get())
            WarmCache.begin(c.channel(),recipewire$tags.get(),recipewire$recipes==null?null:recipewire$recipes.get());
    }
    @Inject(method="startIfReady()V",at=@At("RETURN"))
    private void recipewire$done(CallbackInfo ci){WarmCache.finish();}
    @Inject(method="m_6213_",at=@At("HEAD"))
    private void recipewire$reload(CallbackInfo ci){WarmCache.invalidate();}
    @Inject(method="lambda$register$1",at=@At("HEAD"))
    private void recipewire$leave(CallbackInfo ci){
        recipewire$recipes=null;recipewire$link=null;recipewire$tags=null;WarmCache.abort();
    }
}
