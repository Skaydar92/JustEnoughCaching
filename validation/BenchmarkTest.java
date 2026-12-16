package dev.justenoughcaching;
import java.nio.file.*;
import com.google.gson.JsonParser;

public class BenchmarkTest {
    public static void main(String[] args)throws Exception{
        boolean multiple=args[0].endsWith("-multiple");
        if(multiple)args[0]="enabled";
        Benchmark.login();
        assert !Benchmark.waiting();
        Benchmark.connect();Benchmark.login();
        assert Benchmark.waiting();
        Benchmark.begin("packet");
        if(args[0].equals("baseline"))Benchmark.end("packet");
        Benchmark.recipeEvent();
        if(!multiple)Benchmark.patternCounts(41,32);
        Benchmark.begin("gt_machine");Benchmark.end("gt_machine");
        Benchmark.begin("jei");Benchmark.plugin("test",1000000);Benchmark.end("jei");
        if(args[0].equals("enabled")){Benchmark.end("packet");Benchmark.world();Benchmark.world();}
        if(multiple){Benchmark.begin("packet");Benchmark.end("packet");}
        Benchmark.play();Benchmark.open();if(args[0].equals("enabled"))Benchmark.beforeRender();Benchmark.rendered();
        Benchmark.logout();
        Path dir=Path.of("jec-benchmarks");
        for(int i=0;i<200;i++){
            Thread.sleep(25);
            if(!Files.exists(dir))continue;
            try(var files=Files.list(dir)){
                var json=files.filter(p->p.toString().endsWith(".json")).findFirst();
                if(json.isEmpty())continue;
                var obj=JsonParser.parseString(Files.readString(json.get())).getAsJsonObject();
                if(obj.get("inventory_ms").isJsonNull())continue;
                assert obj.get("world_render_ms").isJsonNull()==args[0].equals("baseline");
                assert obj.get("inventory_render_ms").isJsonNull()==args[0].equals("baseline");
                if(args[0].equals("enabled"))assert Math.abs(obj.get("inventory_before_render_ms").getAsDouble()+obj.get("inventory_render_ms").getAsDouble()-obj.get("inventory_ms").getAsDouble())<0.001;
                if(args[0].equals("enabled")){
                    double sum=obj.get("world_render_ms").getAsDouble()+obj.get("render_to_screen_clear_ms").getAsDouble();
                    assert Math.abs(sum-obj.get("join_ms").getAsDouble())<0.001;
                }
                if(!multiple && args[0].equals("enabled")){
                    double pre=obj.get("packet_to_event_ms").getAsDouble()+obj.get("event_to_jei_ms").getAsDouble();
                    assert Math.abs(pre-obj.get("packet_before_jei_ms").getAsDouble())<0.001;
                }else assert obj.get("packet_to_event_ms").isJsonNull() && obj.get("event_to_jei_ms").isJsonNull();
                if(multiple)assert obj.get("gt_drop_hits").isJsonNull();
                else assert obj.get("gt_drop_hits").getAsInt()==32 && obj.get("gt_drop_calls").getAsInt()==41;
                assert obj.get("gt_machine_ms").getAsDouble()>0;
                assert obj.get("gt_veins_ms").isJsonNull();
                if(multiple){
                    assert obj.get("packet_calls").getAsInt()==2;
                    for(String key:java.util.List.of("login_to_packet_ms","packet_to_frame_ms","packet_before_jei_ms","packet_after_jei_ms"))
                        assert obj.get(key).isJsonNull();
                }else{
                    double phases=obj.get("login_to_packet_ms").getAsDouble()+obj.get("packet_ms").getAsDouble()+obj.get("packet_to_frame_ms").getAsDouble();
                    assert Math.abs(phases-obj.get("login_to_frame_ms").getAsDouble())<0.001;
                    if(args[0].equals("enabled")){
                        double packet=obj.get("packet_before_jei_ms").getAsDouble()+obj.get("jei_ms").getAsDouble()+obj.get("packet_after_jei_ms").getAsDouble();
                        assert Math.abs(packet-obj.get("packet_ms").getAsDouble())<0.001;
                    }else assert obj.get("packet_before_jei_ms").isJsonNull() && obj.get("packet_after_jei_ms").isJsonNull();
                }
                assert obj.get("network").getAsString().equals("LAN");
                assert obj.get("mode").getAsString().equals(args[0]);
                assert obj.get("search_ms").isJsonNull();
                assert obj.get("packet_ms").getAsDouble()>0;
                assert obj.get("recipe_plugins_ms").getAsJsonObject().get("test").getAsDouble()==1;
                assert Files.readAllLines(dir.resolve(obj.get("id").getAsString()+".csv")).size()==2;
                System.out.println("PASS "+args[0]);return;
            }
        }
        throw new AssertionError("Export timed out");
    }
}
