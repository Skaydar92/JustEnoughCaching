package dev.recipewire;
import java.nio.file.*;
import java.util.Properties;
import java.io.IOException;

// Module options are read once. Explicit launcher flags take precedence.
public final class Settings {
    private static final Properties options=new Properties();
    private Settings(){}
    static void load(){
        var path=Path.of("config","recipewire.properties");
        try{
            Files.createDirectories(path.getParent());
            if(Files.notExists(path))Files.writeString(path,"# Restart after editing. true or false.\ndisabled=false\nmemoryOnly=false\nserverOnly=false\ntraceParts=false\n",StandardOpenOption.CREATE_NEW);
            try(var in=Files.newInputStream(path)){options.load(in);}
        }catch(IOException|IllegalArgumentException ex){
            org.slf4j.LoggerFactory.getLogger("recipewire").warn("Cannot read {}",path,ex);
        }
    }
    public static boolean flag(String key){
        String option=key.substring(key.indexOf('.')+1);
        String override=System.getProperty("recipewire."+option,System.getProperty(key));
        return Boolean.parseBoolean(override!=null?override:options.getProperty(option,"false"));
    }
}
