package com.gyan.soraai;
import android.security.keystore.*;import android.util.Base64;
import java.nio.charset.StandardCharsets;import java.security.KeyStore;import javax.crypto.*;import javax.crypto.spec.GCMParameterSpec;
public class Crypto{
 private static SecretKey key()throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(!ks.containsAlias("sora_key")){KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
   g.init(new KeyGenParameterSpec.Builder("sora_key",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());g.generateKey();}
  return (SecretKey)ks.getKey("sora_key",null);}
 public static String enc(String s){try{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
  byte[] iv=c.getIV(),ct=c.doFinal(s.getBytes(StandardCharsets.UTF_8));byte[] out=new byte[iv.length+ct.length];
  System.arraycopy(iv,0,out,0,iv.length);System.arraycopy(ct,0,out,iv.length,ct.length);
  return Base64.encodeToString(out,Base64.NO_WRAP);}catch(Exception e){return "";}}
 public static String dec(String s){if(s==null||s.isEmpty())return "";try{byte[] all=Base64.decode(s,Base64.NO_WRAP);
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,all,0,12));
  return new String(c.doFinal(all,12,all.length-12),StandardCharsets.UTF_8);}catch(Exception e){return "";}}
}
