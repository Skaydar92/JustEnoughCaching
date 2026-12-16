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
    final Map<Key,int[][]> rows=new HashMap<>();
    final Map<Stack,Integer> ids=new HashMap<>();
    final List<Stack> stacks=new ArrayList<>();
    private RecipeManager recipes;
    private ITypedIngredient<?>[] current;
    long used;
    private int hits,attempts,gtHits,gtSeen,gtRetained,shapelessHits;
    private final Map<Key,java.lang.ref.WeakReference<Object>> gtOriginal=new HashMap<>();
    private boolean gtEnabled;
    private final AnvilSuppliers anvil=new AnvilSuppliers();
    private boolean warned;
    void open(RecipeManager manager){
        anvil.reset();
        recipes=dev.jeicache.Settings.flag("recipewire.noSuppliers")?null:manager;
        current=new ITypedIngredient<?>[stacks.size()];hits=attempts=shapelessHits=gtSeen=gtHits=gtRetained=0;
        gtEnabled=!dev.jeicache.Settings.flag("recipewire.noGT");
    }
    void close(){
        anvil.report();
        recipes=null;current=null;
        LOG.info("Create automatic shapeless suppliers reused {}",shapelessHits);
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
        try{
            if(recipes!=null && recipe instanceof mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe){
                var direct=anvil.resolve(recipe,category,manager,roles);
                if(direct!=null)return direct;
            }
            if(recipes!=null && recipe instanceof Recipe<?> r){
                var type=category.getRecipeType().getUid();
                String uid=type.toString();
                boolean gt=uid.startsWith("gtceu:");
                if(gt)gtSeen++;
                if(eligible(uid) && (!gt || gtEnabled)){
                    boolean retained=false;
                    var id=r.m_6423_();
                    if(id!=null){
                        int mask=0;
                        for(var role:roles)mask|=1<<role.ordinal();
                        key=new Key(type,id,r.getClass().getName(),category.getClass().getName(),mask);
                        var previous=gt?gtOriginal.get(key):null;
                        retained=previous!=null && previous.get()==r;
                        if(retained)gtRetained++;
                        if(!retained && recipes.m_44043_(id).orElse(null)!=r)key=null;
                    }
                    if(key!=null){
                        attempts++;
                        var row=rows.get(key);
                        if(row!=null){
                            var result=restore(row,index->fresh(index,manager));
                            if(result!=null){if(uid.equals("create:automatic_shapeless"))shapelessHits++;if(gt){gtHits++;if(!retained)gtOriginal.put(key,new java.lang.ref.WeakReference<>(recipe));}hits++;return result;}
                            rows.remove(key);
                        }
                    }
                }
            }
        }catch(RuntimeException e){if(key!=null)rows.remove(key);key=null;warn(e);}
        var normal=IngredientSupplierHelper.getIngredientSupplier(recipe,category,manager,roles);
        if(key!=null && used<LIMIT && normal!=null){
            try{
                remember(key,normal);
                if(rows.containsKey(key) && key.category.toString().startsWith("gtceu:")){
                    gtOriginal.put(key,new java.lang.ref.WeakReference<>(recipe));used+=96;
                }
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
    void remember(Key key,RecipeIngredientSupplier supplier){
        if(!supplier.getFocusLinks().isEmpty())return;
        int[][] row=new int[ROLES.length][];
        long cost=256;
        for(var role:ROLES){
            var list=supplier.getIngredients(role);
            if(list.isEmpty())continue;
            if(list.size()>4096)return;
            int[] values=new int[list.size()];
            int i=0;
            for(var item:list){
                int id=intern(item);
                if(id<0)return;
                values[i++]=id;
            }
            row[role.ordinal()]=values;cost+=24L+4L*values.length;
        }
        if(cost>256 && used+cost<=LIMIT){rows.put(key,row);used+=cost;}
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
    RecipeIngredientSupplier restore(int[][] row,java.util.function.IntFunction<ITypedIngredient<?>> factory){
        var map=new EnumMap<RecipeIngredientRole,List<ITypedIngredient<?>>>(RecipeIngredientRole.class);
        for(var role:ROLES){
            var group=row[role.ordinal()];
            if(group==null)continue;
            var list=new ArrayList<ITypedIngredient<?>>(group.length);
            for(int id:group){
                if(id>=current.length)current=Arrays.copyOf(current,Math.max(id+1,current.length*2+16));
                var item=current[id];
                if(item==null){
                    item=factory.apply(id);
                    if(item==null)return null;
                    current[id]=item;
                }
                list.add(item);
            }
            map.put(role,list);
        }
        return new RecipeIngredientSupplier(map);
    }
}
