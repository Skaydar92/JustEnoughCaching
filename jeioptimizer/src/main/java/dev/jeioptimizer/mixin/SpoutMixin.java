package dev.jeioptimizer.mixin;
import dev.jeioptimizer.FluidPlan;
import java.util.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.simibubi.create.compat.jei.category.SpoutCategory",remap=false)
abstract class SpoutMixin {
    @Shadow public static void consumeRecipes(java.util.function.Consumer<net.minecraft.world.item.crafting.Recipe<?>> out,mezz.jei.api.runtime.IIngredientManager manager){throw new AssertionError();}
    @Inject(method="consumeRecipes",at=@At("HEAD"),cancellable=true)
    private static void recipewire$auditSpout(java.util.function.Consumer<net.minecraft.world.item.crafting.Recipe<?>> out,mezz.jei.api.runtime.IIngredientManager manager,CallbackInfo ci){
        if(dev.jeioptimizer.FluidAudit.run("spout",out,manager,SpoutMixin::consumeRecipes))ci.cancel();
    }
    @Redirect(method="consumeRecipes",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;getCapability(Lnet/minecraftforge/common/capabilities/Capability;)Lnet/minecraftforge/common/util/LazyOptional;",ordinal=0))
    private static <T> net.minecraftforge.common.util.LazyOptional<T> recipewire$originalSpout(net.minecraft.world.item.ItemStack stack,net.minecraftforge.common.capabilities.Capability<T> type){
        var cap=stack.getCapability(type);
        var plan=FluidPlan.current();
        if(plan!=null){
            plan.original=stack;
            plan.handlerType=null;
            if(cap.isPresent() && cap.orElse(null) instanceof IFluidHandlerItem handler)
                plan.handlerType=handler.getClass().getName();
        }
        return cap;
    }
    @Redirect(method="consumeRecipes",at=@At(value="INVOKE",target="Lnet/minecraftforge/fluids/capability/IFluidHandlerItem;getFluidInTank(I)Lnet/minecraftforge/fluids/FluidStack;"))
    private static FluidStack recipewire$tank(IFluidHandlerItem handler,int slot){
        var stack=handler.getFluidInTank(slot);
        var plan=FluidPlan.current();
        if(plan!=null)plan.tank(handler,stack);
        return stack;
    }
    @Redirect(method="consumeRecipes",at=@At(value="INVOKE",target="Ljava/util/Collection;iterator()Ljava/util/Iterator;",ordinal=1))
    private static Iterator<FluidStack> recipewire$fluids(Collection<FluidStack> fluids){
        var plan=FluidPlan.current();
        return plan==null?fluids.iterator():plan.select(fluids);
    }
}
