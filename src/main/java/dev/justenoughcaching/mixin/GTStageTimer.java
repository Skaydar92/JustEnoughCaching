package dev.justenoughcaching.mixin;

import dev.justenoughcaching.Benchmark;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Observe the original GTCEu calls, including class initialization and JEI registration.
@Pseudo
@Mixin(targets="com.gregtechceu.gtceu.integration.jei.GTJEIPlugin",remap=false)
abstract class GTStageTimer {
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.BEFORE,
        target="Lcom/gregtechceu/gtceu/integration/jei/multipage/MultiblockInfoCategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$begin_multiblock(CallbackInfo ci){ Benchmark.begin("gt_multiblock"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.AFTER,
        target="Lcom/gregtechceu/gtceu/integration/jei/multipage/MultiblockInfoCategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$end_multiblock(CallbackInfo ci){ Benchmark.end("gt_multiblock"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.BEFORE,
        target="Lcom/gregtechceu/gtceu/integration/jei/recipe/GTRecipeJEICategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$begin_machine(CallbackInfo ci){ Benchmark.begin("gt_machine"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.AFTER,
        target="Lcom/gregtechceu/gtceu/integration/jei/recipe/GTRecipeJEICategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$end_machine(CallbackInfo ci){ Benchmark.end("gt_machine"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.BEFORE,
        target="Lcom/gregtechceu/gtceu/integration/jei/oreprocessing/GTOreProcessingInfoCategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$begin_processing(CallbackInfo ci){ Benchmark.begin("gt_processing"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.AFTER,
        target="Lcom/gregtechceu/gtceu/integration/jei/oreprocessing/GTOreProcessingInfoCategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$end_processing(CallbackInfo ci){ Benchmark.end("gt_processing"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.BEFORE,
        target="Lcom/gregtechceu/gtceu/integration/jei/orevein/GTOreVeinInfoCategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$begin_veins(CallbackInfo ci){ Benchmark.begin("gt_veins"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.AFTER,
        target="Lcom/gregtechceu/gtceu/integration/jei/orevein/GTOreVeinInfoCategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$end_veins(CallbackInfo ci){ Benchmark.end("gt_veins"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.BEFORE,
        target="Lcom/gregtechceu/gtceu/integration/jei/orevein/GTBedrockFluidInfoCategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$begin_bedrock_fluid(CallbackInfo ci){ Benchmark.begin("gt_bedrock_fluid"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.AFTER,
        target="Lcom/gregtechceu/gtceu/integration/jei/orevein/GTBedrockFluidInfoCategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$end_bedrock_fluid(CallbackInfo ci){ Benchmark.end("gt_bedrock_fluid"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.BEFORE,
        target="Lcom/gregtechceu/gtceu/integration/jei/orevein/GTBedrockOreInfoCategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$begin_bedrock_ore(CallbackInfo ci){ Benchmark.begin("gt_bedrock_ore"); }
    @Inject(method="registerRecipes",at=@At(value="INVOKE",shift=At.Shift.AFTER,
        target="Lcom/gregtechceu/gtceu/integration/jei/orevein/GTBedrockOreInfoCategory;registerRecipes(Lmezz/jei/api/registration/IRecipeRegistration;)V"))
    private void jec$end_bedrock_ore(CallbackInfo ci){ Benchmark.end("gt_bedrock_ore"); }
}
