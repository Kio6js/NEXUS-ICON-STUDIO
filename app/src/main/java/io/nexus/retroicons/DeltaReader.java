package io.nexus.retroicons;
import java.io.*;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.zip.*;
public final class DeltaReader {
 static byte[] hash(File f)throws Exception{
  MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] buf=new byte[65536];
  try(InputStream in=new BufferedInputStream(new FileInputStream(f))){int n;while((n=in.read(buf))!=-1)md.update(buf,0,n);}return md.digest();
 }
 public static int build(File base, InputStream stream,byte[] pub,File tmp,int current)throws Exception{
  byte[] buf=new byte[65536],sig=new byte[384],old=new byte[32],next=new byte[32];
  Signature verifier=Signature.getInstance("SHA256withRSA");
  verifier.initVerify(KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(pub)));
  try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(stream));RandomAccessFile src=new RandomAccessFile(base,"r")){
   ZipEntry entry=zip.getNextEntry();
   if(entry==null||!"update.bin".equals(entry.getName()))throw new IOException("Expected signed update.bin");
   DataInputStream in=new DataInputStream(zip);in.readFully(sig);
   byte[] header=new byte[80];in.readFully(header);
   verifier.update(header);if(!verifier.verify(sig))throw new IOException("Invalid signature");
   DataInputStream h=new DataInputStream(new ByteArrayInputStream(header));
   if(h.readInt()!=0x4e585332||h.readInt()!=current)throw new IOException("Wrong base version");
   int version=h.readInt(),remain=h.readInt();
   if(version<=current||remain<1||remain>256*1024*1024)throw new IOException("Invalid target");
   h.readFully(old);h.readFully(next);
   if(!MessageDigest.isEqual(hash(base),old))throw new IOException("Base APK mismatch");
   MessageDigest digest=MessageDigest.getInstance("SHA-256");
   try(OutputStream out=new DigestOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)),digest)){
    for(int ops=0;remain>0;ops++){
     int pos=in.readInt(),size=in.readInt();
     if(ops>50000||size<=0||size>remain||pos< -1||(pos>=0&&(long)pos+size>src.length()))throw new IOException("Invalid block");
     remain-=size;if(pos>=0)src.seek(pos);
     while(size>0){int n=Math.min(size,buf.length);if(pos<0)in.readFully(buf,0,n);else src.readFully(buf,0,n);out.write(buf,0,n);size-=n;}
    }
   }
   if(in.read()!=-1||!MessageDigest.isEqual(next,digest.digest()))throw new IOException("Corrupt APK");
   return version;
  }catch(Exception ex){tmp.delete();throw ex;}
 }
}
