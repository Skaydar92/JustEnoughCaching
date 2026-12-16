package dev.jeicache;

import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.library.ingredients.RecipeIngredientSupplier;

// Force each supplier to escape. Compare identical workloads in separate JVMs.
public final class RestoreAllocation {
    private static volatile RecipeIngredientSupplier sink;
    private static final int COUNT=100_000;
    private static void run(SupplierCache cache,int[][] row){
        for(int i=0;i<COUNT;i++)
            sink=cache.restore(row,id->new SupplierTest.TestValue("ingredient"+id));
    }
    public static void main(String[] args){
        var bean=(ThreadMXBean)ManagementFactory.getThreadMXBean();
        if(!bean.isThreadAllocatedMemorySupported())throw new UnsupportedOperationException();
        bean.setThreadAllocatedMemoryEnabled(true);
        long thread=Thread.currentThread().getId();
        var cache=new SupplierCache();
        cache.open(null);
        for(int size:new int[]{1,2,8,64}){
            int[][] row=new int[RecipeIngredientRole.values().length][];
            row[RecipeIngredientRole.INPUT.ordinal()]=java.util.stream.IntStream.range(0,size).toArray();
            row[RecipeIngredientRole.OUTPUT.ordinal()]=new int[]{0};
            run(cache,row);
            long[] bytes=new long[5];
            for(int j=0;j<bytes.length;j++){
                long start=bean.getThreadAllocatedBytes(thread);
                run(cache,row);
                bytes[j]=(bean.getThreadAllocatedBytes(thread)-start)/COUNT;
            }
            Arrays.sort(bytes);
            assert sink.getIngredients(RecipeIngredientRole.INPUT).size()==size;
            assert sink.getIngredients(RecipeIngredientRole.OUTPUT).size()==1;
            System.out.printf("%s inputs=%d bytes/supplier=%d%n",args[0],size,bytes[2]);
        }
        cache.close();
    }
}
