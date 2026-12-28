package io.nexus.retroicons;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Build;
import org.json.*;
import java.util.*;
import java.io.*;

/** Portable backup contract; hidden state and device-specific recovery flags never travel. */
final class MigrationEngine {
 static final int SCHEMA=1;
 static File source(Context c){return new File(c.getFilesDir(),"nexus-workshop-source.png");}
 static File render(Context c){return new File(c.getFilesDir(),"nexus-workshop.png");}
 static File font(Context c){return new File(c.getFilesDir(),"custom-ui-font");}
 static JSONObject obj(String raw){try{return new JSONObject(raw);}catch(Exception e){return new JSONObject();}}
 static JSONObject snapshot(Context c)throws Exception{
    SharedPreferences s=StudioPrefs.store(c);JSONObject j=new JSONObject();
    j.put("format","nexus-retro-migration");j.put("schema",SCHEMA);j.put("release","2.0.2 Borealis");j.put("appearance",AppearancePrefs.load(c).json());j.put("studio",StudioPrefs.exportProfile(c));
    JSONArray favorites=new JSONArray();ArrayList<String> ids=new ArrayList<>(c.getSharedPreferences("nexus_favorites",0).getStringSet("ids",Collections.emptySet()));Collections.sort(ids);for(String id:ids)favorites.put(id);
    j.put("favorites",favorites);j.put("collections",obj(s.getString("collections","{}")));j.put("manual_mappings",obj(s.getString("manual_mappings","{}")));
    JSONObject w=new JSONObject();w.put("tint",s.getInt("workshop_tint",0xff4b78b1));w.put("corner",StudioPrefs.number(c,"workshop_corner",72,100));w.put("gloss",StudioPrefs.number(c,"workshop_gloss",66,100));j.put("workshop",w);
    j.put("fallback_preview",s.getBoolean("fallback_preview",false));j.put("hide_duplicates",s.getBoolean("hide_duplicates",false));
    return j;
 }
 static void include(Map<String,byte[]> data,String name,File f)throws IOException{if(f.isFile())try(FileInputStream in=new FileInputStream(f)){data.put(name,MigrationArchive.readBounded(in,MigrationArchive.LIMITS.get(name)));}}
 static Map<String,byte[]> data(Context c)throws Exception{
    Map<String,byte[]> data=new LinkedHashMap<>();data.put("profile.json",snapshot(c).toString(2).getBytes("UTF-8"));
    include(data,"workshop/source.png",source(c));include(data,"workshop/render.png",render(c));if("custom".equals(AppearancePrefs.load(c).font))include(data,"font/custom-ui-font",font(c));
    return data;
 }
 static void export(Context c,Uri uri)throws Exception{
    MigrationArchive.write(c.getContentResolver().openOutputStream(uri),data(c));
 }
 static final class Import {
    final JSONObject profile;final Map<String,byte[]> data;final AppearancePrefs appearance;final Set<String> favorites;final JSONObject collections,mappings;
    Import(JSONObject profile,Map<String,byte[]> data,AppearancePrefs appearance,Set<String> favorites,JSONObject collections,JSONObject mappings){this.profile=profile;this.data=data;this.appearance=appearance;this.favorites=favorites;this.collections=collections;this.mappings=mappings;}
 }
 static boolean validId(String id,Set<String> valid){return valid.contains(id);}
 static Import parse(Context c,Uri uri,Set<String> valid)throws Exception{
    return parse(c,MigrationArchive.read(c.getContentResolver().openInputStream(uri)),valid);
 }
 static Import parse(Context c,Map<String,byte[]> data,Set<String> valid)throws Exception{
    JSONObject p=new JSONObject(new String(data.get("profile.json"),"UTF-8"));
    if(!"nexus-retro-migration".equals(p.optString("format"))||p.optInt("schema")!=SCHEMA)throw new IOException("Unsupported migration format");
    AppearancePrefs a=AppearancePrefs.parse(p.getJSONObject("appearance"));p.getJSONObject("studio");p.getJSONObject("workshop");
    JSONArray f=p.getJSONArray("favorites");Set<String> favorites=new HashSet<>();for(int i=0;i<f.length();i++)if(validId(f.optString(i),valid))favorites.add(f.optString(i));
    JSONObject cols=p.getJSONObject("collections"),clean=new JSONObject();
    for(Iterator<String> it=cols.keys();it.hasNext();){String name=it.next();if(name.length()>48||name.trim().isEmpty())throw new IOException("Invalid collection");JSONArray val=cols.getJSONArray(name),out=new JSONArray();Set<String> seen=new HashSet<>();for(int i=0;i<val.length();i++){String id=val.optString(i);if(validId(id,valid)&&seen.add(id))out.put(id);}clean.put(name,out);}
    JSONObject m=p.getJSONObject("manual_mappings"),maps=new JSONObject();for(Iterator<String> it=m.keys();it.hasNext();){String comp=it.next(),id=m.optString(comp);if(comp.matches("[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+")&&validId(id,valid))maps.put(comp,id);}
    for(String name:Arrays.asList("workshop/source.png","workshop/render.png"))if(data.containsKey(name)){byte[] image=data.get(name);BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(image,0,image.length,o);if(o.outWidth<=0||o.outHeight<=0||o.outWidth>1024||o.outHeight>1024||!"image/png".equals(o.outMimeType))throw new IOException("Invalid workshop PNG");}
    if(data.containsKey("font/custom-ui-font")){File tmp=File.createTempFile("validate-font-",".tmp",c.getCacheDir());try{try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data.get("font/custom-ui-font"));}if(Typeface.createFromFile(tmp)==null)throw new IOException("Invalid font");}finally{tmp.delete();}}
    if("custom".equals(a.font)&&!data.containsKey("font/custom-ui-font")&&!font(c).isFile())a.font="auto";
    return new Import(p,data,a,favorites,clean,maps);
 }
 // Stage every imported file before replacing. Keep original files until all stages commit.
 static void replaceFiles(Context c,Map<String,byte[]> data)throws IOException{
    Map<String,File> targets=new LinkedHashMap<>();targets.put("workshop/source.png",source(c));targets.put("workshop/render.png",render(c));targets.put("font/custom-ui-font",font(c));
    Map<File,File> staged=new LinkedHashMap<>(),rollback=new LinkedHashMap<>();Set<File> committed=new HashSet<>();
    try{
       for(Map.Entry<String,File> e:targets.entrySet())if(data.containsKey(e.getKey())){File dst=e.getValue(),tmp=File.createTempFile("migration-",".stage",c.getFilesDir());staged.put(dst,tmp);try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data.get(e.getKey()));out.getFD().sync();}}
       for(Map.Entry<File,File> e:staged.entrySet()){File dst=e.getKey();if(dst.exists()){File prev=File.createTempFile("migration-",".old",c.getFilesDir());if(!prev.delete()||!dst.renameTo(prev))throw new IOException("Could not stage original");rollback.put(dst,prev);}if(!e.getValue().renameTo(dst))throw new IOException("Could not install file");committed.add(dst);}
    }catch(IOException e){for(File dst:committed)dst.delete();for(Map.Entry<File,File> old:rollback.entrySet())old.getValue().renameTo(old.getKey());throw e;}
    finally{for(File tmp:staged.values())tmp.delete();}
    for(File prev:rollback.values())prev.delete();
 }
 static void apply(Context c,Import x)throws Exception{
    replaceFiles(c,x.data);JSONObject w=x.profile.getJSONObject("workshop");
    x.appearance.save(c);StudioPrefs.importProfile(c,x.profile.getJSONObject("studio"));
    c.getSharedPreferences("nexus_favorites",0).edit().putStringSet("ids",x.favorites).apply();
    StudioPrefs.store(c).edit().putString("collections",x.collections.toString()).putString("manual_mappings",x.mappings.toString())
       .putInt("workshop_tint",w.optInt("tint",0xff4b78b1)).putInt("workshop_corner",Math.max(0,Math.min(100,w.optInt("corner",72)))).putInt("workshop_gloss",Math.max(0,Math.min(100,w.optInt("gloss",66))))
       .putBoolean("fallback_preview",x.profile.optBoolean("fallback_preview",false)).putBoolean("hide_duplicates",x.profile.optBoolean("hide_duplicates",false)).apply();
    AdaptiveBrandEngine.switchTo(c,AdaptiveBrandEngine.target(c,x.appearance),false);
 }
}
