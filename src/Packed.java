package dev.recipewire;

import java.util.Arrays;
import java.util.zip.*;

// Compress only when the stored result is smaller. Raw length zero denotes raw bytes.
record Packed(int rawLength, byte[] bytes) {
    static Packed of(byte[] input){
        if(input.length<512)return new Packed(0,input);
        var codec=new Deflater(Deflater.BEST_SPEED);
        try{
            codec.setInput(input);
            codec.finish();
            byte[] buf=new byte[Math.min(input.length,8192)];
            int used=0;
            while(!codec.finished()){
                if(used==buf.length){
                    if(used==input.length)return new Packed(0,input);
                    buf=Arrays.copyOf(buf,Math.min(input.length,used*2));
                }
                int n=codec.deflate(buf,used,buf.length-used);
                if(n==0)return new Packed(0,input);
                used+=n;
            }
            return used<input.length?new Packed(input.length,Arrays.copyOf(buf,used)):new Packed(0,input);
        }finally{codec.end();}
    }
    byte[] unpack(){
        if(rawLength==0)return bytes;
        var codec=new Inflater();
        try{
            codec.setInput(bytes);
            byte[] out=new byte[rawLength];
            int pos=0;
            while(pos<rawLength){
                int n=codec.inflate(out,pos,rawLength-pos);
                if(n==0)throw new IllegalArgumentException("Incomplete snapshot");
                pos+=n;
            }
            if(!codec.finished() || codec.getRemaining()!=0)throw new IllegalArgumentException("Invalid snapshot length");
            return out;
        }catch(DataFormatException e){throw new IllegalArgumentException(e);}
        finally{codec.end();}
    }
    long cost(){return 48L+bytes.length;}
}
