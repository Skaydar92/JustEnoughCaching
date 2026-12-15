package dev.jeicache.mixin;

import dev.jeicache.SearchCache;
import java.util.ArrayList;
import mezz.jei.modshade.org.apache.lucene.store.Directory;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="mezz.jei.common.search.LuceneSearchStorage",remap=false)
abstract class SearchMixin {
    @Shadow @Final private ArrayList<?> pending;
    @Shadow @Final private Directory directory;
    @Shadow @Final private java.util.List<Object> values;
    @Shadow @Final private java.util.Map<Object,Integer> valueIds;
    @Shadow private boolean readerDirty;
    @Unique private boolean recipewire$first=true;
    @Unique private boolean recipewire$save;

    @Inject(method="refresh",at=@At("HEAD"))
    private void recipewire$restore(CallbackInfo ci){
        if(!recipewire$first || pending.isEmpty())return;
        recipewire$first=false;
        if(pending.size()<1000 || dev.jeicache.Settings.flag("recipewire.disabled") ||
                dev.jeicache.Settings.flag("recipewire.noSearch"))return;
        if(SearchCache.restore(directory,pending,values,valueIds)){
            pending.clear();
            readerDirty=true;
        }else recipewire$save=true;
    }
    @Inject(method="refresh",at=@At(value="INVOKE",target="Ljava/util/ArrayList;clear()V"))
    private void recipewire$saveIndex(CallbackInfo ci){
        if(recipewire$save){
            recipewire$save=false;
            SearchCache.save(directory,pending);
        }
    }
}
