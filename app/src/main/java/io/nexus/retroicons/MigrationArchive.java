package io.nexus.retroicons;

import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Bounded, versioned, path-independent transport for Java and future Compose clients. */
final class MigrationArchive {
    static final Map<String,Integer> LIMITS;
    static {LinkedHashMap<String,Integer> m=new LinkedHashMap<>();
        m.put("profile.json",1024*1024);m.put("workshop/source.png",2*1024*1024);
        m.put("workshop/render.png",2*1024*1024);m.put("font/custom-ui-font",8*1024*1024);
        LIMITS=Collections.unmodifiableMap(m);}
    static byte[] readBounded(InputStream in,int max)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
        while((n=in.read(b))!=-1){if(out.size()>(max-n))throw new IOException("Entry too large");out.write(b,0,n);}return out.toByteArray();
    }
    static void write(OutputStream raw,Map<String,byte[]> files)throws IOException{
        if(raw==null||!files.containsKey("profile.json"))throw new IOException("Missing profile");
        for(Map.Entry<String,byte[]> e:files.entrySet()){Integer cap=LIMITS.get(e.getKey());if(cap==null||e.getValue().length>cap)throw new IOException("Invalid entry");}
        try(ZipOutputStream zip=new ZipOutputStream(raw)){for(String name:LIMITS.keySet())if(files.containsKey(name)){zip.putNextEntry(new ZipEntry(name));zip.write(files.get(name));zip.closeEntry();}}
    }
    static Map<String,byte[]> read(InputStream raw)throws IOException{
        if(raw==null)throw new IOException("Missing stream");
        Map<String,byte[]> result=new LinkedHashMap<>();
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(raw))){
            for(ZipEntry e;(e=zip.getNextEntry())!=null;){String n=e.getName();Integer cap=LIMITS.get(n);
                if(e.isDirectory()||cap==null||result.containsKey(n)||e.getSize()>cap)throw new IOException("Invalid archive entry");
                result.put(n,readBounded(zip,cap));zip.closeEntry();}
        }
        if(!result.containsKey("profile.json"))throw new IOException("Missing profile");
        return result;
    }
}
