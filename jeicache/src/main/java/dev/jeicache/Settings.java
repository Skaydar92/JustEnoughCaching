package dev.jeicache;
import java.nio.file.*;
import java.util.Properties;
import java.io.IOException;

// Module options are read once. Explicit launcher flags take precedence.
public final class Settings {
    private static final Properties options=new Properties();
    private Settings(){}
    static void load(){
        var path=Path.of("config","jeicache.properties");
        try{
            Files.createDirectories(path.getParent());
            if(Files.notExists(path))Files.writeString(path,"# Restart after editing. true or false.\ndisabled=false\nmemoryOnly=false\nnoWarm=false\nnoSearch=false\nnoDiskSearch=false\nnoSearchPatch=false\nnoDiskJei=false\nnoAnvilPrep=false\nnoAnvilSuppliers=false\nnoSuppliers=false\nnoGT=false\nnoTips=false\nsmallCache=false\n",StandardOpenOption.CREATE_NEW);
            try(var in=Files.newInputStream(path)){options.load(in);}
        }catch(IOException|IllegalArgumentException ex){
            org.slf4j.LoggerFactory.getLogger("jeicache").warn("Cannot read {}",path,ex);
        }
    }
    public static boolean flag(String key){
        String option=key.substring(key.indexOf('.')+1);
        String override=System.getProperty("jeicache."+option,System.getProperty(key));
        return Boolean.parseBoolean(override!=null?override:options.getProperty(option,"false"));
    }
}
