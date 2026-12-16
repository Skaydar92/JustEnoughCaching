package dev.jeicache;

import java.util.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.security.*;
import mezz.jei.modshade.org.apache.lucene.store.*;
import mezz.jei.modshade.org.apache.lucene.index.*;
import mezz.jei.modshade.org.apache.lucene.document.*;

final class SearchDisk {
    static final int MAX=32<<20, WIDTH=36, MAX_EDIT=256;
    static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("jeicache");
    // A group is all the keys for one numeric value ID, preserving multiplicity.
    // Sort SHA-256 digests so saved and current groups can be merged in linear time.
    record Group(int id,byte[] hash,List<String> keys){}
    record Layout(String signature,Group[] sorted,int count){}
    // Encode exactly the previous DataOutputStream format, avoiding per-character
    // synchronized stream writes and a fresh byte array for each value ID.
    static final class GroupHasher {
        private byte[] bytes=new byte[512];
        private final MessageDigest sha;
        GroupHasher(MessageDigest sha){this.sha=sha;}
        byte[] hash(List<String> terms){
            int length=4;
            for(String term:terms)length=Math.addExact(length,Math.addExact(4,Math.multiplyExact(term.length(),2)));
            if(length>bytes.length)bytes=new byte[length];
            put(0,terms.size());
            int at=4;
            for(String term:terms){
                put(at,term.length());at+=4;
                for(int i=0;i<term.length();i++){
                    char ch=term.charAt(i);
                    bytes[at++]=(byte)(ch>>>8);
                    bytes[at++]=(byte)ch;
                }
            }
            sha.update(bytes,0,at);
            return sha.digest();
        }
        private void put(int at,int value){
            bytes[at]=(byte)(value>>>24);bytes[at+1]=(byte)(value>>>16);
            bytes[at+2]=(byte)(value>>>8);bytes[at+3]=(byte)value;
        }
    }
    static Layout layout(List<?> entries)throws Exception{
        if(entries.isEmpty() || entries.size()>400000)return null;
        var type=entries.get(0).getClass();
        if(!type.getName().equals("mezz.jei.common.search.LuceneSearchStorage$Entry"))return null;
        var key=type.getDeclaredField("key");var id=type.getDeclaredField("valueId");
        key.setAccessible(true);id.setAccessible(true);
        var groups=new ArrayList<ArrayList<String>>();
        for(var e:entries){
            int i=id.getInt(e);
            if(i<0 || i>=entries.size())return null;
            while(groups.size()<=i)groups.add(new ArrayList<>(1));
            groups.get(i).add((String)key.get(e));
        }
        var sorted=new Group[groups.size()];
        var digest=MessageDigest.getInstance("SHA-256");
        var hasher=new GroupHasher(digest);
        for(int i=0;i<groups.size();i++){
            var terms=groups.get(i);
            if(terms.isEmpty())return null;
            if(terms.size()>1)terms.sort(null);
            sorted[i]=new Group(i,hasher.hash(terms),terms);
        }
        Arrays.sort(sorted,(a,b)->Arrays.compareUnsigned(a.hash,b.hash));
        for(var g:sorted)digest.update(g.hash);
        return new Layout(HexFormat.of().formatHex(digest.digest()),sorted,entries.size());
    }
    static void capture(WarmCache c,Directory source,List<?> keys)throws Exception{
        var layout=layout(keys);
        if(layout==null)return;
        long remaining=MAX-4L-WIDTH*layout.sorted.length;
        var files=new TreeMap<String,byte[]>();
        for(String name:source.listAll()){
            long len=source.fileLength(name);
            if((remaining-=len)<0 || files.size()>=126 || name.startsWith("rw."))return;
            byte[] data=new byte[(int)len];
            try(var in=source.openInput(name,IOContext.READONCE)){in.readBytes(data,0,data.length);}
            files.put(name,data);
        }
        if(files.isEmpty())return;
        var b=ByteBuffer.allocate(WIDTH*layout.sorted.length);
        for(var g:layout.sorted)b.put(g.hash).putInt(g.id);
        files.put("rw.groups",b.array());
        files.put("rw.count",ByteBuffer.allocate(4).putInt(keys.size()).array());
        c.search.remove(layout.signature);
        for(var index:c.search.values())for(byte[] bytes:index.values())remaining-=bytes.length;
        while(remaining<0 || c.search.size()>=6){
            var evicted=c.search.remove(c.search.keySet().iterator().next());
            for(byte[] bytes:evicted.values())remaining+=bytes.length;
        }
        c.search.put(layout.signature,files);
        LOG.info("JEI search captured {} entries for {} values",keys.size(),layout.sorted.length);
    }
    record Plan(Map<String,byte[]> files,int docs,int[] liveBySlot,int[] deleted,Map<Integer,List<String>> added){}
    static Plan align(Map<String,byte[]> files,Layout layout){
        byte[] raw=files.get("rw.groups"),n=files.get("rw.count");
        if(raw==null || raw.length%WIDTH!=0 || n==null || n.length!=4)return null;
        int docs=ByteBuffer.wrap(n).getInt(), prior=raw.length/WIDTH, count=layout.sorted.length;
        if(Math.abs((long)docs-layout.count)>4096 || Math.abs(prior-count)>MAX_EDIT)return null;
        var old=ByteBuffer.wrap(raw);
        boolean[] seen=new boolean[prior],used=new boolean[count];
        int[] bySlot=new int[count];Arrays.fill(bySlot,-1);
        int j=0,matched=0;
        for(int pos=0;pos<raw.length;pos+=WIDTH){
            int slot=old.getInt(pos+32);
            if(slot<0 || slot>=prior || seen[slot])return null;
            seen[slot]=true;
            if(slot>=count)continue;
            while(j<count){
                Group g=layout.sorted[j];
                int cmp=Arrays.compareUnsigned(g.hash,0,32,raw,pos,pos+32);
                if(cmp>0)break;
                j++;
                if(cmp==0){bySlot[slot]=g.id;used[g.id]=true;matched++;break;}
            }
        }
        if(prior-matched>MAX_EDIT || count-matched>MAX_EDIT || matched*100L<98L*Math.min(count,prior))return null;
        int[] deleted=new int[prior-matched];int d=0;
        for(int i=0;i<prior;i++)if(i>=count || bySlot[i]<0)deleted[d++]=i;
        var added=new LinkedHashMap<Integer,List<String>>();
        int slot=0,total=0;
        for(var g:layout.sorted)if(!used[g.id]){
            while(bySlot[slot]>=0)slot++;
            bySlot[slot]=g.id;added.put(slot,g.keys);
            if((total+=g.keys.size())>4096)return null;
        }
        return new Plan(files,docs,bySlot,deleted,added);
    }
    static void patch(Directory stage,Plan plan)throws IOException{
        var config=new IndexWriterConfig().setMergePolicy(NoMergePolicy.INSTANCE);
        try(var writer=new IndexWriter(stage,config)){
            if(plan.deleted.length!=0)writer.deleteDocuments(IntPoint.newSetQuery("value",plan.deleted));
            for(var e:plan.added.entrySet())for(String key:e.getValue()){
                var doc=new Document();
                doc.add(new StringField("key",key,Field.Store.NO));
                doc.add(new NumericDocValuesField("value",e.getKey()));
                doc.add(new IntPoint("value",e.getKey()));
                writer.addDocument(doc);
            }
        }
    }
    static boolean restore(WarmCache c,Directory target,List<?> keys,List<Object> values,Map<Object,Integer> valueIds)throws Exception{
        if(c.search.isEmpty() || target.listAll().length!=0 || values==null || values.getClass()!=ArrayList.class ||
            valueIds==null || valueIds.getClass()!=IdentityHashMap.class)return false;
        var layout=layout(keys);
        if(layout==null || values.size()!=layout.sorted.length || values.size()!=valueIds.size())return false;
        Plan plan=null;
        var exact=c.search.get(layout.signature);
        if(exact!=null)plan=align(exact,layout);
        else if(!dev.jeicache.Settings.flag("recipewire.noSearchPatch")){
            for(var files:c.search.values()){
                var alt=align(files,layout);
                if(alt!=null && (plan==null || alt.added.size()+alt.deleted.length<plan.added.size()+plan.deleted.length))plan=alt;
            }
        }
        if(plan==null)return false;
        Object[] reordered=new Object[values.size()];
        for(int i=0;i<reordered.length;i++){
            int live=plan.liveBySlot[i];var value=values.get(live);
            if(value==null || !Integer.valueOf(live).equals(valueIds.get(value)))return false;
            reordered[i]=value;
        }
        boolean edit=plan.deleted.length!=0 || !plan.added.isEmpty();
        try(var stage=new ByteBuffersDirectory()){
            for(var e:plan.files.entrySet()){
                if(e.getKey().startsWith("rw."))continue;
                try(var out=stage.createOutput(e.getKey(),IOContext.DEFAULT)){out.writeBytes(e.getValue(),0,e.getValue().length);}
            }
            try(var reader=DirectoryReader.open(stage)){if(reader.numDocs()!=plan.docs)return false;}
            if(edit){
                patch(stage,plan);
                try(var reader=DirectoryReader.open(stage)){if(reader.numDocs()!=keys.size())return false;}
                LOG.info("JEI search PATCH {} entries, {} groups deleted, {} written",keys.size(),plan.deleted.length,plan.added.size());
            }
            try{
                for(String f:stage.listAll())target.copyFrom(stage,f,f,IOContext.DEFAULT);
            }catch(Exception e){
                for(String f:target.listAll())target.deleteFile(f);
                throw e;
            }
            for(int i=0;i<reordered.length;i++){
                values.set(i,reordered[i]);valueIds.put(reordered[i],i);
            }
            return true;
        }
    }
}
