package dev.jeioptimizer.mixin;

import dev.jeioptimizer.JerOverlap;
import java.util.function.BooleanSupplier;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.level.storage.loot.LootDataManager;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="jeresources.util.LootTableHelper",remap=false)
abstract class JerMixin {
    @Inject(method="getLootDataManager",at=@At("HEAD"))
    private static void recipewire$beforeLoot(CallbackInfoReturnable<LootDataManager> ci){
        JerOverlap.beforeRead();
    }
    @Redirect(method="getLootDataManager",at=@At(value="INVOKE",target="Lnet/minecraft/client/Minecraft;m_18701_(Ljava/util/function/BooleanSupplier;)V"))
    private static void recipewire$waitLoot(@Coerce Object client,BooleanSupplier done){
        JerOverlap.waitFor((BlockableEventLoop<?>)client,done);
    }
}
