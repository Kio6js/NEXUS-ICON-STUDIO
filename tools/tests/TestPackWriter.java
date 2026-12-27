package io.nexus.retroicons;
import java.io.*;
import java.util.zip.*;
public class TestPackWriter{
 public static void main(String[] args)throws Exception{
 java.util.Properties keys=new java.util.Properties();try(InputStream in=new FileInputStream(args[1]+"/ids")){keys.load(in);}
 try(ZipFile app=new ZipFile(args[0])){
 for(String year:new String[]{"2007","2010","2012","2026","hyper","mono"}){
 try(InputStream idx=app.getInputStream(app.getEntry("assets/"+year+".idx"));OutputStream out=new FileOutputStream(args[1]+"/"+year+".apk")){
 PackWriter.write(idx,name->app.getInputStream(app.getEntry(keys.getProperty("era"+year+"_"+name))),out);
 }
 System.out.println("PASS "+year);
 }
 }
 }
}
