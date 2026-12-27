package io.nexus.retroicons;

import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Reusable streaming ZIP writer and byte-level verification, independent of Android UI. */
final class BackupArchive {
    interface Writer {void write(OutputStream out)throws Exception;}
    interface Cancel {void check()throws InterruptedIOException;}
    static final class Entry {
        final String name;final Writer writer;
        Entry(String name,Writer writer){this.name=name;this.writer=writer;}
    }
    interface Progress {void onEntry(int written,int total);}
    static void create(File target,List<Entry> entries,Cancel cancel,Progress progress)throws Exception{
        HashSet<String> expected=new HashSet<>();
        try(ZipOutputStream zip=new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(target),65536))){
            zip.setLevel(Deflater.NO_COMPRESSION);int done=0;
            for(Entry e:entries){
                cancel.check();
                if(e.name.startsWith("/")||e.name.contains("..")||e.name.contains("\\")||!expected.add(e.name))throw new IOException("Unsafe or duplicate archive entry");
                ZipEntry z=new ZipEntry(e.name);zip.putNextEntry(z);e.writer.write(zip);zip.closeEntry();progress.onEntry(++done,entries.size());
            }
        }
        cancel.check();verify(target,expected,cancel);
    }
    static void verify(File file,Set<String> expected,Cancel cancel)throws Exception {
        HashSet<String> names=new HashSet<>();byte[] buf=new byte[65536];
        try(ZipFile zip=new ZipFile(file)){
            Enumeration<? extends ZipEntry> list=zip.entries();
            while(list.hasMoreElements()){
                cancel.check();ZipEntry e=list.nextElement();if(!names.add(e.getName()))throw new IOException("Duplicate ZIP entry");
                CRC32 crc=new CRC32();long bytes=0;
                try(InputStream in=zip.getInputStream(e)){int n;while((n=in.read(buf))!=-1){crc.update(buf,0,n);bytes+=n;}}
                if(bytes!=e.getSize()||crc.getValue()!=e.getCrc())throw new IOException("ZIP verification failed: "+e.getName());
            }
        }
        if(!names.equals(expected))throw new IOException("ZIP contents differ from selected profile");
    }
    private static final ThreadLocal<byte[]> TRANSFER_BUFFER=new ThreadLocal<byte[]>(){protected byte[] initialValue(){return new byte[65536];}};
    static void transfer(InputStream in,OutputStream out)throws IOException{
        byte[] b=TRANSFER_BUFFER.get();int n;while((n=in.read(b))!=-1)out.write(b,0,n);
    }
    static Entry text(String name,String text){return new Entry(name,out->out.write(text.getBytes("UTF-8")));}
}
