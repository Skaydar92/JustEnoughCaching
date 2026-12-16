package dev.jeicache;
import java.util.*;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.ingredients.*;

final class SupplierTest {
    record TestValue(String value) implements ITypedIngredient<String>{
        public IIngredientType<String> getType(){throw new UnsupportedOperationException();}
        public String getIngredient(){return value;}
        public ITypedIngredient<String> normalize(IIngredientHelper<String> h){return this;}
    }
    static void run(){
        assert SupplierCache.eligible("gtceu:assembler");
        assert SupplierCache.eligible("create:automatic_shaped");
        assert SupplierCache.eligible("create:automatic_shapeless");
        assert !SupplierCache.eligible("create:draining");
        var left=new TestValue("left");var right=new TestValue("right");var result=new TestValue("result");
        var anvil=AnvilSuppliers.build(left,right,result);
        assert anvil.getIngredients(RecipeIngredientRole.INPUT).equals(List.of(left,right));
        assert anvil.getIngredients(RecipeIngredientRole.OUTPUT).equals(List.of(result));
        assert anvil.getFocusLinks().size()==1;
        var slots=anvil.getFocusLinks().get(0).slots();
        assert slots.size()==3 && slots.get(1).ingredients().equals(List.of(right));
        assert slots.get(2).role()==RecipeIngredientRole.OUTPUT;
        System.out.println("PASS: direct anvil supplier roles, order and three linked slots");
        var cache=new SupplierCache();
        cache.open(null);
        int[][] row=new int[RecipeIngredientRole.values().length][];
        var input=RecipeIngredientRole.INPUT;
        var output=RecipeIngredientRole.OUTPUT;
        row[input.ordinal()]=new int[]{2,1,2};
        row[output.ordinal()]=new int[]{1};
        var a=cache.restore(row,i->new TestValue("first"+i));
        assert a.getIngredients(input).stream().map(t->t.getIngredient()).toList().equals(List.of("first2","first1","first2"));
        assert a.getIngredients(input).get(1)==a.getIngredients(output).get(0);
        assert a.getFocusLinks().isEmpty();
        cache.close();
        cache.open(null);
        assert cache.restore(row,i->null)==null;
        var b=cache.restore(row,i->new TestValue("second"+i));
        assert b.getIngredients(output).get(0).getIngredient().equals("second1");
        assert b.getIngredients(input).get(0)!=a.getIngredients(input).get(0);
        cache.close();
        System.out.println("PASS: synthetic JEI supplier roles, order, duplicates, fallback and fresh session values");
    }
}
