package io.nexus.retroicons;
import java.io.*;
import java.security.*;
/** Reconstruct the signed launcher edition using the existing unmodified WebP resources. */
final class PackWriter {
 interface Images {InputStream open(String name)throws IOException;}
 static void write(InputStream index, Images images, OutputStream sink)throws Exception{
  DataInputStream input=new DataInputStream(new BufferedInputStream(index));
  MessageDigest sha=MessageDigest.getInstance("SHA-256");
  DigestOutputStream out=new DigestOutputStream(new BufferedOutputStream(sink),sha);
  byte[] expected=new byte[32],buf=new byte[32768];input.readFully(expected);
  for(int n=0;;n++){
   if(n>1505)throw new IOException("Bad index");
   if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
   int len=input.readInt();
   while(len>0){int size=Math.min(buf.length,len);input.readFully(buf,0,size);out.write(buf,0,size);len-=size;}
   input.mark(1);if(input.read()==-1)break;input.reset();
   try(InputStream src=images.open(input.readUTF())){
    int got;while((got=src.read(buf))!=-1)out.write(buf,0,got);
   }
  }
  out.flush();
  if(!MessageDigest.isEqual(expected,sha.digest()))throw new IOException("Pack checksum mismatch");
 }
}
