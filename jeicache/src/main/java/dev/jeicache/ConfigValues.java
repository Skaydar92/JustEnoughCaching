package dev.jeicache;

import java.io.*;
import java.util.*;
import com.google.gson.stream.*;
import static java.nio.charset.StandardCharsets.UTF_8;

// Limit normalization to known config files. Unrecognized syntax falls back to raw bytes.
final class ConfigValues {
    static boolean supported(String path){
        if(clientIni(path))return true;
        return switch(path){
            case "powah.json5","packetfixer.properties","oculus.properties" -> true;
            default -> false;
        };
    }
    private static boolean clientIni(String path){
        return path.equals(java.nio.file.Path.of("jei","client","jei-client.ini").toString());
    }
    static String digest(String path,byte[] bytes){
        try{
            var f=new Fingerprint();
            if(clientIni(path)){
                // Match MezzConfig's full-line comments and blank lines only.
                // Keep section names, values, duplicates and order verbatim.
                String text=UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();
                var comment=java.util.regex.Pattern.compile("\\s*#.*");
                f.value("jei-client-lines-v1");
                text.lines().filter(line->!line.isBlank() && !comment.matcher(line).matches()).forEach(f::value);
            }else if(path.equals("powah.json5")){
                String text=UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();
                try(var reader=new JsonReader(new StringReader(text))){
                    reader.setLenient(true);
                    if(reader.peek()!=JsonToken.BEGIN_OBJECT)throw new IOException();
                    f.value("object-v1");f.value(node(reader,0));
                    if(reader.peek()!=JsonToken.END_DOCUMENT)throw new IOException();
                }
            }else{
                var props=new Properties();
                props.load(new ByteArrayInputStream(bytes));
                f.value("properties-v1");
                for(String k:new TreeSet<>(props.stringPropertyNames())){
                    f.value(k);f.value(props.getProperty(k));
                }
            }
            return f.finish();
        }catch(IOException|RuntimeException e){
            return HexFormat.of().formatHex(Fingerprint.sha(bytes));
        }
    }
    private static String node(JsonReader reader,int depth)throws IOException{
        if(depth>64)throw new IOException();
        var f=new Fingerprint();
        var kind=reader.peek();
        f.value(kind.name());
        switch(kind){
            case BEGIN_OBJECT -> {
                reader.beginObject();
                var children=new TreeMap<String,String>();
                while(reader.hasNext()){
                    String name=reader.nextName();
                    if(children.put(name,node(reader,depth+1))!=null)throw new IOException();
                }
                reader.endObject();
                children.forEach((k,v)->{f.value(k);f.value(v);});
            }
            case BEGIN_ARRAY -> {
                reader.beginArray();
                while(reader.hasNext())f.value(node(reader,depth+1));
                reader.endArray();
            }
            case BOOLEAN -> f.value(reader.nextBoolean());
            case NULL -> reader.nextNull();
            case NUMBER,STRING -> f.value(reader.nextString());
            default -> throw new IOException();
        }
        return f.finish();
    }
}
