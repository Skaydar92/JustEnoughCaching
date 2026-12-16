package dev.jeioptimizer;

import java.util.*;
import java.util.function.Function;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStackSimple;
import org.slf4j.LoggerFactory;

// Local to one Create enumeration. The original loop still checks stack tags
// and runs the handler for every candidate in its original order.
public final class FluidPlan {
    static final class Groups<K,V> {
        final IdentityHashMap<K,List<V>> index=new IdentityHashMap<>();
        Groups(Collection<V> source,Function<V,K> key){
            for(V v:source)index.computeIfAbsent(key.apply(v),k->new ArrayList<>()).add(v);
        }
        List<V> select(K key){return index.getOrDefault(key,List.of());}
    }
    private Collection<FluidStack> source;
    private int size;
    private Groups<Object,FluidStack> groups;
    private FluidStack single;
    private boolean inPlace;
    SpoutIndices indices;
    public String handlerType;
    public net.minecraft.world.item.ItemStack original;
    private long pruned;
    private int tanks;
    private long start;
    public static boolean standard(Object handler){
        return handler!=null && (handler.getClass()==FluidHandlerItemStack.class ||
            handler.getClass()==FluidHandlerItemStackSimple.class);
    }
    public static FluidPlan current(){
        var c=OptimizerSession.active();return c==null?null:c.fluids;
    }
    public static boolean enabled(){
        var c=OptimizerSession.active();
        if(c==null || !Candidates.enabled("noCreate") || !Candidates.enabled("noFluidPlan"))return false;
        var create=net.minecraftforge.fml.ModList.get().getModContainerById("create");
        return create.isPresent() && create.get().getModInfo().getVersion().toString().equals("6.0.8");
    }
    public static void begin(){
        var c=OptimizerSession.active();
        c.fluids=new FluidPlan();c.fluids.start=System.nanoTime();
    }
    public static void end(String name){
        var c=OptimizerSession.active();
        if(c==null || c.fluids==null)return;
        var p=c.fluids;c.fluids=null;
        LoggerFactory.getLogger("jeioptimizer").info("Create {} took {} ms, {} single tanks, {} fluid pairs skipped",
            name,(System.nanoTime()-p.start)/1000000,p.tanks,p.pruned);
    }
    static boolean sameContainer(Object handler){
        if(standard(handler))return true;
        if(!(handler instanceof FluidHandlerItemStack || handler instanceof FluidHandlerItemStackSimple))return false;
        // Exact GTCEu implementations inheriting the stock in-place fill operation.
        return switch(handler.getClass().getName()){
            case "com.gregtechceu.gtceu.api.misc.forge.FilteredFluidHandlerItemStack",
                 "com.gregtechceu.gtceu.api.misc.forge.FilteredFluidHandlerItemStackSimple",
                 "com.gregtechceu.gtceu.api.misc.forge.ThermalFluidHandlerItemStack",
                 "com.gregtechceu.gtceu.api.misc.forge.SimpleThermalFluidHandlerItemStack" -> true;
            default -> false;
        };
    }
    // Forge 47 FluidBucketWrapper.fill returns zero for these containers.
    // Create discards the resulting unchanged item. Never assume this for subclasses.
    static boolean rejectsFill(int count,boolean milk,boolean occupied){
        return count!=1 || milk || occupied;
    }
    public void tank(IFluidHandlerItem handler,FluidStack stack){
        tanks++;single=stack;
        // The listed handler implementations only edit NBT on the same
        // container. Create rejects same-item filling results. Unknown implementations retain the normal checks.
        inPlace=sameContainer(handler) && original!=null && handler.getContainer()==original;
        // Create 6.0.8 GenericItemFilling rejects this exact wrapper on other item classes.
        if(original!=null && handler.getClass()==net.minecraftforge.fluids.capability.wrappers.FluidBucketWrapper.class){
            var item=original.m_41720_();
            boolean milk=item instanceof net.minecraft.world.item.MilkBucketItem;
            if(item.getClass()!=net.minecraft.world.item.BucketItem.class && !milk)inPlace=true;
            else if(handler.getContainer()==original && rejectsFill(original.m_41613_(),milk,!stack.isEmpty()))inPlace=true;
        }
    }
    public Iterator<FluidStack> select(Collection<FluidStack> fluids){
        var held=single;single=null;
        boolean skip=inPlace;inPlace=false;
        if(skip){pruned+=fluids.size();return Collections.emptyIterator();}
        if(held==null || held.isEmpty())
            return indices==null?fluids.iterator():indices.select(original,handlerType,fluids);
        if(held.getClass()!=FluidStack.class || fluids.size()<32)return fluids.iterator();
        if(source!=fluids || size!=fluids.size()){
            groups=new Groups<>(fluids,FluidStack::getFluid);
            source=fluids;size=fluids.size();
        }
        var result=groups.select(held.getFluid());
        pruned+=size-result.size();
        return result.iterator();
    }
}
