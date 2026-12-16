package dev.justenoughcaching;

import dev.jeioptimizer.PreviewIndex;
import java.util.*;

public class PreviewTest {
    public static void main(String[] args){
        assert BenchmarkGate.supported("1.20.1.12","15.4.12");
        assert !BenchmarkGate.supported(null,"15.4.12");
        assert !BenchmarkGate.supported("1.20.1.12",null);
        assert !BenchmarkGate.supported("1.20.1.13","15.4.12");
        assert !BenchmarkGate.supported("1.20.1.12","15.4.13");
        System.out.println("PASS version and absence checks");
        var alternatives=List.of("anvil:0","anvil:1","anvil:1");
        String item=new String("anvil");
        int[] conversions={0};
        for(boolean strict:new boolean[]{false,true}){
            var index=new PreviewIndex<String,String,String>(alternatives);
            for(int i=0;i<10000;i++){
                assert index.prepare(k->{conversions[0]++;return k;},k->item,s->strict);
                assert index.containsKey(new String("anvil:1"));
                assert !index.containsKey("anvil:2");
                assert index.containsItem(item) && !index.containsItem(new String("anvil"));
                assert index.exactOnly()==strict;
            }
        }
        assert conversions[0]==6;
        System.out.println("PASS two independent scans, 3 alternatives, 10000 checks each, 6 conversions");
        var bad=new PreviewIndex<String,String,String>(alternatives);
        assert !bad.prepare(k->{throw new IllegalArgumentException();},k->item,s->false);
        assert !bad.ready() && !bad.prepare(k->k,k->item,s->false);
        System.out.println("PASS invalid conversion falls back for remainder of scan");
    }
}
