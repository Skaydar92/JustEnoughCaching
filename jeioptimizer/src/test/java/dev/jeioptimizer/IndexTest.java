package dev.jeioptimizer;
import java.util.*;
final class IndexTest {
    static void run(){
        Random rng=new Random(42);
        var keys=new ArrayList<Object>();
        for(int i=0;i<100;i++)keys.add(new Object());
        var values=new ArrayList<Integer>();
        var options=new HashMap<Integer,List<Object>>();
        for(int i=0;i<6000;i++){
            values.add(i);
            if(i%7==0)values.add(i);
            if(i%13==0)continue;
            Object a=keys.get(rng.nextInt(keys.size()));
            options.put(i,List.of(a,a,keys.get(rng.nextInt(keys.size()))));
        }
        var fluids=new FluidPlan.Groups<>(values,v->keys.get(v%100));
        for(Object key:keys){
            var scan=values.stream().filter(v->keys.get(v%100)==key).toList();
            assert fluids.select(key).equals(scan);
        }
        assert fluids.select(new Object()).isEmpty();
        assert !FluidPlan.standard(new Object());
        System.out.println("PASS: fluid grouping matches 100 ordered full scans, including duplicates and missing fluids");
        var index=new Candidates<Object,Integer>(values,options::get);
        keys.add(new Object());
        for(Object k:keys){
            var expected=values.stream().filter(v->!options.containsKey(v)||options.get(v).contains(k)).toList();
            assert index.select(k).equals(expected);
        }
        System.out.println("PASS: 101 ordered candidate comparisons with repeated values, duplicate keys, unknowns and misses");
    }
}
