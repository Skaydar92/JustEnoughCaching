package dev.jeioptimizer;
import java.util.*;
public class Check { public static void main(String[] args) throws Exception {
IndexTest.run();
        assert !FluidPlan.rejectsFill(1,false,false);
        assert FluidPlan.rejectsFill(1,false,true);
        assert FluidPlan.rejectsFill(1,true,false);
        assert FluidPlan.rejectsFill(2,false,false);
        System.out.println("PASS: empty single bucket remains eligible, occupied, milk and stacked excluded");
        var remote=new io.netty.channel.embedded.EmbeddedChannel(){
            @Override protected java.net.SocketAddress remoteAddress0(){
                return new java.net.InetSocketAddress("127.0.0.1",25565);
            }
        };
        var local=new io.netty.channel.embedded.EmbeddedChannel();
        assert !JerOverlap.eligible(local) && !JerOverlap.eligible(null);
        assert JerOverlap.eligible(remote);
        for(String flag:List.of("disabled","noWarm","noEarlyJer","noJerOverlap")){
            System.setProperty("jeioptimizer."+flag,"true");
            assert !JerOverlap.eligible(remote);
            System.clearProperty("jeioptimizer."+flag);
        }
        remote.finishAndReleaseAll();local.finishAndReleaseAll();
        assert !JerOverlap.eligible(remote);
        System.out.println("PASS: early JER restricted to live remote connections with optimization enabled");
        int[] calls={0};
        JerOverlap.intercept(()->calls[0]++);
        JerOverlap.launch(()->JerOverlap.intercept(()->calls[0]++));
        assert calls[0]==2;
        JerOverlap.launch(()->{JerOverlap.beforeRead();JerOverlap.intercept(()->calls[0]++);});
        assert calls[0]==2;
        JerOverlap.beforeRead();JerOverlap.finish();assert calls[0]==3;
        System.out.println("PASS: JER wait deferred only on guarded launch and drained once");
        var a13="00".repeat(32);var b13="ff".repeat(32);
        var sig13=FluidAudit.signature(new java.util.ArrayList<>(java.util.List.of(a13,b13,a13)));
        assert sig13.equals(FluidAudit.signature(new java.util.ArrayList<>(java.util.List.of(a13,a13,b13))));
        assert !sig13.equals(FluidAudit.signature(new java.util.ArrayList<>(java.util.List.of(a13,b13,b13))));
        assert !sig13.equals(FluidAudit.signature(new java.util.ArrayList<>(java.util.List.of(a13,b13))));
        var audit13=new OptimizerSession(null);
        assert FluidAudit.compare(audit13,"spout",a13,a13,5,5);
        assert audit13.proofs.get("spout").equals(a13);
        assert !FluidAudit.compare(audit13,"spout",a13,b13,5,5);
        assert audit13.blocked.contains("spout") && audit13.proofs.isEmpty();
        var scrolls=new Scrolls();
        Object spell=new String("a"),copy=new String("a");
        scrolls.add(spell,1,"first");assert scrolls.get(spell,1).equals("first");
        assert scrolls.get(spell,2)==null && scrolls.get(copy,1)==null;
        scrolls.clear();assert scrolls.get(spell,1)==null;
        System.out.println("PASS: arcane memo separated by identity, level and session");
        System.out.println("PASS: audit mismatch blocks shortcuts and clears prior reference");
        System.out.println("PASS: recipe comparison ignores order but detects changed and missing duplicates");

    }
}
