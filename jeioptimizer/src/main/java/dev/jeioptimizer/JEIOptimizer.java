package dev.jeioptimizer;
public final class JEIOptimizer {
    public JEIOptimizer(){
        Settings.load();
        
        org.slf4j.LoggerFactory.getLogger("jeioptimizer").info("JEIOptimizer 0.16.0-alpha.1 loaded");
    }
}
