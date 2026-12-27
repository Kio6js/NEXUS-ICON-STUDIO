package io.nexus.retroicons;
import java.io.*;
import java.util.*;
import java.util.zip.*;
final class TestMigration{
 static void expectFailure(byte[] data)throws Exception{try{MigrationArchive.read(new ByteArrayInputStream(data));throw new AssertionError("Malformed archive accepted");}catch(IOException expected){}}
 static byte[] zip(String name,byte[] content)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();try(ZipOutputStream z=new ZipOutputStream(b)){z.putNextEntry(new ZipEntry(name));z.write(content);z.closeEntry();}return b.toByteArray();}
 public static void main(String[] args)throws Exception{
  LinkedHashMap<String,byte[]> files=new LinkedHashMap<>();
  files.put("profile.json","{\"format\":\"nexus-retro-migration\",\"schema\":1}".getBytes("UTF-8"));files.put("workshop/source.png",new byte[]{1,2,3});files.put("font/custom-ui-font",new byte[]{4,5,6});
  ByteArrayOutputStream b=new ByteArrayOutputStream();MigrationArchive.write(b,files);
  Map<String,byte[]> read=MigrationArchive.read(new ByteArrayInputStream(b.toByteArray()));
  if(!read.keySet().equals(files.keySet()))throw new AssertionError();
  for(String name:files.keySet())if(!Arrays.equals(read.get(name),files.get(name)))throw new AssertionError();
  expectFailure(zip("../profile.json",new byte[1]));expectFailure(zip("settings/hidden",new byte[1]));expectFailure(zip("workshop/source.png",new byte[1]));expectFailure(zip("profile.json",new byte[1024*1024+1]));expectFailure(new byte[]{1,2,3});
  Map<String,byte[]> bad=new HashMap<>(files);bad.put("hidden",new byte[1]);
  try{MigrationArchive.write(new ByteArrayOutputStream(),bad);throw new AssertionError();}catch(IOException expected){}
  System.out.println("PASS: migration ZIP byte-for-byte round trip, bounded entries, no traversal, no hidden state, missing/unknown/oversized entries rejected.");
 }
}
