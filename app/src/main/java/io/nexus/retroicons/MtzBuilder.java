package io.nexus.retroicons;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.net.Uri;
import androidx.core.content.FileProvider;
import java.io.*;
import java.util.*;
import java.util.zip.*;

final class MtzBuilder {
 static final String THEMES="com.android.thememanager";
 static boolean xiaomi(Context c){
  String manufacturer=(android.os.Build.MANUFACTURER+" "+android.os.Build.BRAND).toLowerCase(Locale.ROOT);
  return manufacturer.contains("xiaomi")||manufacturer.contains("redmi")||manufacturer.contains("poco");
 }
 static boolean stock(Context c){
  ResolveInfo ri=c.getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);
  if(ri==null||ri.activityInfo==null)return false;
  String p=ri.activityInfo.packageName;
  return p.equals("com.miui.home")||p.equals("com.mi.android.globallauncher")||p.equals("com.miui.miuilite");
 }
 static String themesVersion(Context c){
  try{return c.getPackageManager().getPackageInfo(THEMES,0).versionName;}catch(Exception e){return "—";}
 }
 static String name(String prefix){String id=LauncherEdition.id(prefix);return "Nexus_"+(id.isEmpty()?"Retro":id)+".mtz";}
 interface Progress {void update(int completed,int total);}
 static synchronized File create(Context c,String prefix,Progress progress)throws Exception{
  if(!StudioPrefs.validEra(prefix).equals(prefix))throw new IOException("Unknown style");
  File dir=new File(c.getCacheDir(),"mtz");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cache unavailable");
  File out=new File(dir,name(prefix)),part=new File(dir,name(prefix)+".tmp");
  Map<String,String> aliases=new LinkedHashMap<>();
  try(BufferedReader br=new BufferedReader(new InputStreamReader(c.getAssets().open(prefix.equals("erahyper_")?"mtz_hyper.tsv":"mtz_regular.tsv"),"UTF-8"))){
   String line;while((line=br.readLine())!=null){String[] a=line.split("\\t",2);if(a.length!=2||!a[0].matches("[A-Za-z0-9_.$]+")||!a[1].matches("[a-z0-9_]+"))throw new IOException("Invalid alias");if(CategoryGroups.supports(prefix,a[1]))aliases.put(a[0],a[1]);}
  }
  // Encode each unique drawable once, then stream it to all package aliases.
  Map<String,List<String>> grouped=new LinkedHashMap<>();
  for(Map.Entry<String,String> a:aliases.entrySet()){List<String> group=grouped.get(a.getValue());if(group==null){group=new ArrayList<>();grouped.put(a.getValue(),group);}group.add(a.getKey());}
  Bitmap preview=Bitmap.createBitmap(640,480,Bitmap.Config.ARGB_8888);
  Canvas canvas=new Canvas(preview);canvas.drawColor(0xff242735);
  int done=0,tiles=0;
  try(ZipOutputStream outer=new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(part)))){
   outer.setLevel(1);
   String label=LauncherEdition.label(prefix);
   String desc="<?xml version=\"1.0\" encoding=\"UTF-8\"?><MIUI-Theme><title>"+label+"</title><author>Kiyarash Farhid</author><designer>Kiyarash Farhid</designer><version>2.0.2</version><uiVersion>14</uiVersion><description>Nexus icons</description></MIUI-Theme>";
   outer.putNextEntry(new ZipEntry("description.xml"));outer.write(desc.getBytes("UTF-8"));outer.closeEntry();
   outer.putNextEntry(new ZipEntry("icons"));
   ZipOutputStream inner=new ZipOutputStream(new FilterOutputStream(outer){@Override public void close()throws IOException{flush();}});
   try{
    inner.setLevel(1);
    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inScaled=false;
    for(Map.Entry<String,List<String>> a:grouped.entrySet()){
     if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
     int id=c.getResources().getIdentifier(prefix+a.getKey(),"drawable",c.getPackageName());
     if(id==0)throw new IOException("Missing image "+a.getKey());
     Bitmap b=BitmapFactory.decodeResource(c.getResources(),id,opts);
     if(b==null)throw new IOException("Invalid image "+a.getKey());
     try{
      ByteArrayOutputStream data=new ByteArrayOutputStream();
      if(!b.compress(Bitmap.CompressFormat.PNG,100,data))throw new IOException("PNG");
      if(tiles<12){int x=20+(tiles%4)*156,y=20+(tiles/4)*149;canvas.drawBitmap(b,null,new Rect(x,y,x+120,y+120),new Paint(3));tiles++;}
      for(String key:a.getValue()){
       inner.putNextEntry(new ZipEntry("res/drawable-xxhdpi/"+key+".png"));data.writeTo(inner);inner.closeEntry();done++;
      }
      progress.update(done,aliases.size());
     }finally{b.recycle();}
    }
    inner.finish();
   }finally{inner.close();}
   outer.closeEntry();
   outer.putNextEntry(new ZipEntry("preview/preview_icons_0.jpg"));preview.compress(Bitmap.CompressFormat.JPEG,90,outer);outer.closeEntry();
   outer.finish();
  }catch(Exception e){part.delete();throw e;}finally{preview.recycle();}
  if(out.exists()&&!out.delete()){part.delete();throw new IOException("Cannot replace preview");}
  if(!part.renameTo(out)){part.delete();throw new IOException("Cannot finalize MTZ");}
  return out;
 }
 static boolean importTheme(Activity a,File file){
  Uri uri=FileProvider.getUriForFile(a,a.getPackageName()+".launcherfiles",file);
  for(String mime:new String[]{"application/x-mtz","application/zip","application/octet-stream"}){
   Intent i=new Intent(Intent.ACTION_VIEW).setPackage(THEMES).setDataAndType(uri,mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   i.setClipData(ClipData.newRawUri("Nexus MTZ",uri));
   if(i.resolveActivity(a.getPackageManager())!=null){try{a.startActivity(i);return true;}catch(RuntimeException ignored){}}
  }
  return false;
 }
 static boolean openThemes(Activity a){
  Intent i=a.getPackageManager().getLaunchIntentForPackage(THEMES);
  if(i==null)return false;
  try{a.startActivity(i);return true;}catch(RuntimeException e){return false;}
 }
}
