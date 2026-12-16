package dev.justenoughcaching;
import java.nio.file.*;
import com.google.gson.JsonParser;

public class BenchmarkTest {
    public static void main(String[] args)throws Exception{
        Benchmark.login();
        assert !Benchmark.waiting();
        Benchmark.connect();Benchmark.login();
        assert Benchmark.waiting();
        Benchmark.begin("packet");Benchmark.end("packet");
        Benchmark.begin("jei");Benchmark.plugin("test",1000000);Benchmark.end("jei");
        if(args[0].equals("enabled")){Benchmark.world();Benchmark.world();}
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
