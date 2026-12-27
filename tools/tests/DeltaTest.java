package io.nexus.retroicons;
import java.io.*;
import java.nio.file.*;
public class DeltaTest{
 public static void main(String[] args)throws Exception{
  byte[] pub=Files.readAllBytes(Paths.get(args[0]));
  try(InputStream stream=new FileInputStream(args[2])){
   int code=DeltaReader.build(new File(args[1]),stream,pub,new File(args[3]),Integer.parseInt(args[4]));
   System.out.println("Verified target "+code);
  }
 }
}
