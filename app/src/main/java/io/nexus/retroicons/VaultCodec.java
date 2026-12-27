package io.nexus.retroicons;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.util.Arrays;
import java.nio.ByteBuffer;
/** Versioned, authenticated local envelope. Password never persisted. */
final class VaultCodec {
 static final int LIMIT=14*1024*1024;
 private static final byte[] MAGIC={'N','X','V','2'};
 private static SecretKeySpec key(char[] pass,byte[] salt)throws Exception{
  PBEKeySpec spec=new PBEKeySpec(pass,salt,210000,256);
  byte[] k=null;try{k=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();return new SecretKeySpec(k,"AES");}finally{spec.clearPassword();if(k!=null)Arrays.fill(k,(byte)0);}
 }
 static byte[] seal(byte[] plain,char[] pass)throws Exception{
  if(pass.length<8||plain.length>LIMIT)throw new IllegalArgumentException();
  byte[] salt=new byte[16],iv=new byte[12];SecureRandom rng=new SecureRandom();rng.nextBytes(salt);rng.nextBytes(iv);
  byte[] header=ByteBuffer.allocate(32).put(MAGIC).put(salt).put(iv).array();
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key(pass,salt),new GCMParameterSpec(128,iv));cipher.updateAAD(header);
  byte[] payload=cipher.doFinal(plain);return ByteBuffer.allocate(header.length+payload.length).put(header).put(payload).array();
 }
 static byte[] open(byte[] box,char[] pass)throws Exception{
  if(box.length<48||box.length>LIMIT+48||!Arrays.equals(MAGIC,Arrays.copyOf(box,4)))throw new IllegalArgumentException();
  byte[] salt=Arrays.copyOfRange(box,4,20),iv=Arrays.copyOfRange(box,20,32);
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(pass,salt),new GCMParameterSpec(128,iv));cipher.updateAAD(box,0,32);return cipher.doFinal(box,32,box.length-32);
 }
}
