package dev.jeicache;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraftforge.fluids.FluidStack;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.library.ingredients.RecipeIngredientSupplier;
import mezz.jei.library.util.IngredientSupplierHelper;
import org.slf4j.LoggerFactory;

// Only detached data survives close(). Never reuse a previous runtime's typed ingredients.
public final class SupplierCache {
    static final long LIMIT=(dev.jeicache.Settings.flag("recipewire.smallCache")?96L:128L)<<20;
    static final RecipeIngredientRole[] ROLES=RecipeIngredientRole.values();
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("jeicache");
    record Key(ResourceLocation category, ResourceLocation recipe, String impl, String handler, int mask){}
    record Stack(boolean fluid, CompoundTag data){}
    static final class Entry {
        final int[][] roles;
        private java.lang.ref.WeakReference<Object> original;
        Entry(int[][] roles){this.roles=roles;}
        boolean matches(Object recipe){return recipe!=null && original!=null && original.refersTo(recipe);}
        void bind(Object recipe){original=new java.lang.ref.WeakReference<>(recipe);}
    }
    Map<Key,int[][]> snapshotRows(){
        var copy=new HashMap<Key,int[][]>(rows.size()*4/3+1);
        rows.forEach((key,entry)->copy.put(key,entry.roles));
        return copy;
    }
    final Map<Key,Entry> rows=new HashMap<>();
    final Map<Stack,Integer> ids=new HashMap<>();
    final List<Stack> stacks=new ArrayList<>();
    private RecipeManager recipes;
    private ITypedIngredient<?>[] current;
    long used;
    private int hits,attempts,gtHits,gtSeen,gtRetained,shapelessHits;
    private long validationNs,restoreNs,fallbackNs;
    private boolean gtEnabled;
    private final AnvilSuppliers anvil=new AnvilSuppliers();
    private boolean warned;
    void open(RecipeManager manager){
        anvil.reset();
        validationNs=restoreNs=fallbackNs=0;
        recipes=dev.jeicache.Settings.flag("recipewire.noSuppliers")?null:manager;
        current=new ITypedIngredient<?>[stacks.size()];hits=attempts=shapelessHits=gtSeen=gtHits=gtRetained=0;
        gtEnabled=!dev.jeicache.Settings.flag("recipewire.noGT");
    }
    void close(){
        anvil.report();
        recipes=null;current=null;
        LOG.info("Create automatic shapeless suppliers reused {}",shapelessHits);
        LOG.info("GTCEu lookup and validation {} ms, restore {} ms, JEI fallback {} ms",validationNs/1000000,restoreNs/1000000,fallbackNs/1000000);
        LOG.info("GTCEu seen {}, same instances {}, reused {}",gtSeen,gtRetained,gtHits);
        LOG.info("JEI ingredient suppliers reused {} of {} eligible, stored {}, distinct stacks {}, estimated {} MiB",hits,attempts,rows.size(),stacks.size(),used>>20);
    }
    static boolean eligible(String id){
        return id.startsWith("gtceu:")||id.equals("minecraft:crafting")||id.equals("create:automatic_shaped")||id.equals("create:automatic_shapeless");
    }
    private void warn(RuntimeException e){
        if(!warned){LOG.warn("Falling back to JEI ingredient generation",e);warned=true;}
    }
    public <T> RecipeIngredientSupplier resolve(T recipe,IRecipeCategory<T> category,IIngredientManager manager,Set<RecipeIngredientRole> roles){
        Key key=null;
        boolean gt=false;
        try{
            if(recipes!=null && recipe instanceof mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe){
                var direct=anvil.resolve(recipe,category,manager,roles);
                if(direct!=null)return direct;
            }
            if(recipes!=null && recipe instanceof Recipe<?> r){
                var type=category.getRecipeType().getUid();
                String uid=type.toString();
                gt=uid.startsWith("gtceu:");
                if(gt)gtSeen++;
                if(eligible(uid) && (!gt || gtEnabled)){
                    long start=gt?System.nanoTime():0;
                    Entry entry=null;
                    boolean retained=false;
                    var id=r.m_6423_();
                    if(id!=null){
                        int mask=0;
                        for(var role:roles)mask|=1<<role.ordinal();
                        key=new Key(type,id,r.getClass().getName(),category.getClass().getName(),mask);
                        entry=rows.get(key);
                        retained=gt && entry!=null && entry.matches(r);
                        if(retained)gtRetained++;
                        if(!retained && recipes.m_44043_(id).orElse(null)!=r)key=null;
                    }
                    if(gt)validationNs+=System.nanoTime()-start;
                    if(key!=null){
                        attempts++;
                        if(entry!=null){
                            if(gt)start=System.nanoTime();
                            var result=restore(entry.roles,index->fresh(index,manager));
                            if(gt)restoreNs+=System.nanoTime()-start;
                            if(result!=null){
                                if(uid.equals("create:automatic_shapeless"))shapelessHits++;
                                if(gt){
                                    gtHits++;
                                    if(!retained)entry.bind(recipe);
                                }
                                hits++;
                                return result;
                            }
                            rows.remove(key);
                        }
                    }
                }
            }
        }catch(RuntimeException e){if(key!=null)rows.remove(key);key=null;warn(e);}
        long fallbackStart=gt?System.nanoTime():0;
        var normal=IngredientSupplierHelper.getIngredientSupplier(recipe,category,manager,roles);
        if(gt)fallbackNs+=System.nanoTime()-fallbackStart;
        if(key!=null && used<LIMIT && normal!=null){
            try{
                var added=remember(key,normal,gt);
                if(gt && added!=null)added.bind(recipe);
            }catch(RuntimeException e){warn(e);}
        }
        return normal;
    }
    private int intern(ITypedIngredient<?> ingredient){
        Stack value;
        if(ingredient.getType()==VanillaTypes.ITEM_STACK && ingredient.getIngredient() instanceof ItemStack s){
            if(s.m_41619_() || s.m_41613_()>127)return -1;
            value=new Stack(false,s.m_41739_(new CompoundTag()));
        }else if(ingredient.getType()==ForgeTypes.FLUID_STACK && ingredient.getIngredient() instanceof FluidStack f){
            if(f.isEmpty())return -1;
            value=new Stack(true,f.writeToNBT(new CompoundTag()));
        }else return -1;
        var id=ids.get(value);
        if(id!=null)return id;
        long cost=160L+value.data.m_263179_();
        if(cost>16384 || used+cost>LIMIT)return -1;
        var frozen=new Stack(value.fluid,value.data.m_6426_());
        int index=stacks.size();
        ids.put(frozen,index);stacks.add(frozen);used+=cost;
        return index;
    }
    Entry remember(Key key,RecipeIngredientSupplier supplier,boolean gt){
        if(!supplier.getFocusLinks().isEmpty())return null;
        int[][] row=new int[ROLES.length][];
        long cost=256;
        for(var role:ROLES){
            var list=supplier.getIngredients(role);
            if(list.isEmpty())continue;
            if(list.size()>4096)return null;
            int[] values=new int[list.size()];
            int i=0;
            for(var item:list){
                int id=intern(item);
                if(id<0)return null;
                values[i++]=id;
            }
            row[role.ordinal()]=values;cost+=24L+4L*values.length;
        }
        if(cost==256)return null;
        if(gt)cost+=96;
        if(used+cost>LIMIT)return null;
        var entry=new Entry(row);
        rows.put(key,entry);
        used+=cost;
        return entry;
    }
    private ITypedIngredient<?> fresh(int id,IIngredientManager manager){
        Stack s=stacks.get(id);
        if(s.fluid){
            var f=FluidStack.loadFluidStackFromNBT(s.data.m_6426_());
            if(f==null || f.isEmpty() || !s.data.equals(f.writeToNBT(new CompoundTag())))return null;
            return manager.createTypedIngredient(ForgeTypes.FLUID_STACK,f).orElse(null);
        }
        var item=ItemStack.m_41712_(s.data.m_6426_());
        if(item.m_41619_() || !s.data.equals(item.m_41739_(new CompoundTag())))return null;
        return manager.createTypedIngredient(VanillaTypes.ITEM_STACK,item).orElse(null);
    }
    // JEI 15.75.0.244 copies the map and uses List.copyOf on each value.
    // Lend out only the temporary map. Nested calls get their own map.
    private EnumMap<RecipeIngredientRole,List<ITypedIngredient<?>>> scratch;

    private ITypedIngredient<?> ingredient(int id,java.util.function.IntFunction<ITypedIngredient<?>> factory){
        if(id>=current.length)current=Arrays.copyOf(current,Math.max(id+1,current.length*2+16));
        var item=current[id];
        if(item==null)current[id]=item=factory.apply(id);
        return item;
    }

    private List<ITypedIngredient<?>> group(int[] ids,java.util.function.IntFunction<ITypedIngredient<?>> factory){
        if(ids.length==0)return List.of();
        var first=ingredient(ids[0],factory);
        if(first==null)return null;
        if(ids.length==1)return List.of(first);
        var second=ingredient(ids[1],factory);
        if(second==null)return null;
        if(ids.length==2)return List.of(first,second);
        var values=new ITypedIngredient<?>[ids.length];
        values[0]=first;
        values[1]=second;
        for(int i=2;i<ids.length;i++){
            values[i]=ingredient(ids[i],factory);
            if(values[i]==null)return null;
        }
        return List.of(values);
    }

    RecipeIngredientSupplier restore(int[][] row,java.util.function.IntFunction<ITypedIngredient<?>> factory){
        var map=scratch;
        scratch=null;
        if(map==null)map=new EnumMap<>(RecipeIngredientRole.class);
        try{
            for(var role:ROLES){
                var ids=row[role.ordinal()];
                if(ids==null)continue;
                var values=group(ids,factory);
                if(values==null)return null;
                map.put(role,values);
            }
            return new RecipeIngredientSupplier(map);
        }finally{
            map.clear();
            scratch=map;
        }
    }
}
