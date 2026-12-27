package io.nexus.retroicons;
import java.util.Arrays;
import java.nio.charset.StandardCharsets;
public class TestVault {
 public static void main(String[] args)throws Exception{
  byte[] plain="Nexus test snapshot".getBytes(StandardCharsets.UTF_8);
  char[] pass="test-password-for-vault".toCharArray();
  byte[] a=VaultCodec.seal(plain,pass),b=VaultCodec.seal(plain,pass);
  if(Arrays.equals(a,b)||!Arrays.equals(plain,VaultCodec.open(a,pass)))throw new AssertionError();
  try{VaultCodec.open(a,"wrong-password".toCharArray());throw new AssertionError("wrong password accepted");}catch(java.security.GeneralSecurityException expected){}
  a[a.length-1]^=1;
  try{VaultCodec.open(a,pass);throw new AssertionError("tampering accepted");}catch(java.security.GeneralSecurityException expected){}
  System.out.println("PASS: Vault round-trip, random envelope, incorrect password and tamper rejection");
 }
}
