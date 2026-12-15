package dev.recipewire.mixin;
import java.util.*;
import dev.recipewire.WarmCache;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.simibubi.create.compat.jei.CreateJEI$CategoryBuilder",remap=false)
abstract class CreateMixin {
    @Redirect(method="lambda$removeRecipes$14",at=@At(value="INVOKE",target="Ljava/util/List;iterator()Ljava/util/Iterator;"))
    private static Iterator<Recipe<?>> recipewire$remove(List<Recipe<?>> source,List<?> ignored,Recipe<?> query){
        return WarmCache.createCandidates(source,query);
    }
    @Redirect(method="lambda$addTypedRecipesExcluding$12",at=@At(value="INVOKE",target="Ljava/util/List;iterator()Ljava/util/Iterator;"))
    private static Iterator<Recipe<?>> recipewire$exclude(List<Recipe<?>> source,List<?> ignored,List<?> dest,Recipe<?> query){
        return WarmCache.createCandidates(source,query);
    }
}
