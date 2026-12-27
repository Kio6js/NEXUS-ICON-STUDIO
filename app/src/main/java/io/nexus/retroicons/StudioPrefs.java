package io.nexus.retroicons;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
final class StudioPrefs {
 static SharedPreferences store(Context c){return c.getSharedPreferences("nexus_studio",0);}
 static String get(Context c,String key,String def){return store(c).getString(key,def);}
 static int number(Context c,String key,int def,int max){return Math.max(0,Math.min(max,store(c).getInt(key,def)));}
 static void set(Context c,String key,String v){store(c).edit().putString(key,v).apply();}
 static void set(Context c,String key,int v){store(c).edit().putInt(key,v).apply();}
 static String era(Context c){return validEra(get(c,"era",""));}
 static String validEra(String v){return AppearancePrefs.valid(v,"","","era2007_","era2010_","era2012_","era2026_","erahyper_","eramono_");}
 static String performance(Context c){return AppearancePrefs.valid(get(c,"performance","balanced"),"balanced","lite","balanced","ultra","ninja");}
 static String dock(Context c,AppearancePrefs p){
  return resolve(c,p,get(c,"dock","auto"));
 }
 static String resolve(Context c,AppearancePrefs p,String requested){
  String d=AppearancePrefs.valid(requested,"auto","auto","liquid","frost","solid","off");
  if("auto".equals(d))d=p.isSteel()?"solid":"liquid";
  if(("lite".equals(performance(c))||"ninja".equals(performance(c))||PerformanceLab.thermal(c)>=3)&&!"off".equals(d))return "solid";
  if(Build.VERSION.SDK_INT<31&&!"off".equals(d))return "solid";
  if(Build.VERSION.SDK_INT<33&&"liquid".equals(d))return "frost";
  return d;
 }
 static boolean scheduledDark(){int h=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);return h>=20||h<7;}
 static org.json.JSONObject exportProfile(Context c)throws org.json.JSONException{
  org.json.JSONObject o=new org.json.JSONObject();o.put("era",era(c));o.put("sky",get(c,"sky",""));o.put("grid211",get(c,"grid211","4×6"));o.put("preview_size",number(c,"preview_size",14,24));o.put("hide_duplicates",store(c).getBoolean("hide_duplicates",false));o.put("dock",get(c,"dock","auto"));o.put("performance",performance(c));o.put("blur",number(c,"blur",8,24));o.put("refraction",number(c,"refraction",22,40));o.put("opacity",number(c,"opacity",35,65));o.put("hand",get(c,"hand","center"));o.put("personality",get(c,"personality",""));o.put("joy",number(c,"joy",55,100));o.put("swing",number(c,"swing",65,100));o.put("icon_mode",AdaptiveBrandEngine.mode(c));return o;
 }
 static void importProfile(Context c,org.json.JSONObject o){
  if(o.has("era"))set(c,"era",validEra(o.optString("era")));
  if(o.has("sky")){String sky=AppearancePrefs.valid(o.optString("sky"),"","aurora","night","wall");if(sky.isEmpty())store(c).edit().remove("sky").apply();else set(c,"sky",sky);}
  if(o.has("grid211"))set(c,"grid211",AppearancePrefs.valid(o.optString("grid211"),"4×6","4×6","5×6","5×7"));
  if(o.has("preview_size"))set(c,"preview_size",Math.max(0,Math.min(24,o.optInt("preview_size",14))));
  if(o.has("hide_duplicates"))store(c).edit().putBoolean("hide_duplicates",o.optBoolean("hide_duplicates")).apply();
  set(c,"dock",AppearancePrefs.valid(o.optString("dock"),"auto","auto","liquid","frost","solid","off"));
  set(c,"performance",AppearancePrefs.valid(o.optString("performance"),"balanced","lite","balanced","ultra","ninja"));
  set(c,"blur",Math.max(0,Math.min(24,o.optInt("blur",8))));set(c,"refraction",Math.max(0,Math.min(40,o.optInt("refraction",22))));set(c,"opacity",Math.max(0,Math.min(65,o.optInt("opacity",35))));
  if(o.has("hand"))set(c,"hand",AppearancePrefs.valid(o.optString("hand"),"center","left","center","right"));
  if(o.optString("personality").isEmpty())store(c).edit().remove("personality").apply();else set(c,"personality",AppearancePrefs.valid(o.optString("personality"),"play","play","minimal","night"));
  if(o.has("joy"))set(c,"joy",Math.max(0,Math.min(100,o.optInt("joy",55))));
  if(o.has("swing"))set(c,"swing",Math.max(0,Math.min(100,o.optInt("swing",65))));
  AdaptiveBrandEngine.state(c).edit().putString("mode",AppearancePrefs.valid(o.optString("icon_mode"),"auto",AdaptiveBrandEngine.MODES)).apply();
 }
}
