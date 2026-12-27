package io.nexus.retroicons;

import android.content.Context;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.ArrayList;

/** Only manages this app's declared launcher aliases. Never modifies other packages. */
final class AdaptiveBrandEngine {
 static final String[] STYLES={"original","material","steel","silk","aqua","void"};
 static final String[] MODES={"auto","theme","pack","original","material","steel","silk","aqua","void"};
 static SharedPreferences state(Context c){return c.getSharedPreferences("nexus_identity",0);}
 static String mode(Context c){return AppearancePrefs.valid(state(c).getString("mode","original"),"original",MODES);}
 static String target(Context c,AppearancePrefs p){
  String m=mode(c);
  if("auto".equals(m))return AppearancePrefs.deviceTheme().id;
  if("theme".equals(m))return (p.theme==ThemeProfile.NEXUS)?"original":p.theme.id;
  if("pack".equals(m)){
   switch(StudioPrefs.era(c)){
    case "eramono_": return "void";
    case "erahyper_": return "silk";
    case "era2012_": return "steel";
    case "era2007_": return "aqua";
    case "era2010_": return "steel";
    case "era2026_": return "material";
    default:return "original";
   }
  }
  return m;
 }
 static int icon(Context c,String style){if("nexus".equals(style)||"candy".equals(style))style="original";return c.getResources().getIdentifier("universal_"+style,"drawable",c.getPackageName());}
 static boolean hidden(Context c){return state(c).getBoolean("hidden",false);}
 static ComponentName component(Context c,String style){return new ComponentName(c.getPackageName(),c.getPackageName()+".Launcher"+style.substring(0,1).toUpperCase(java.util.Locale.ROOT)+style.substring(1));}
 static boolean switchTo(Context c,String style,boolean hide){
  if(hide&&(!state(c).getBoolean("tile_added",false)||!state(c).getBoolean("tile_tested",false)))return false;
  if(!java.util.Arrays.asList(STYLES).contains(style))return false;
  PackageManager pm=c.getPackageManager();
  if(!hide && !hidden(c) && style.equals(state(c).getString("last_style","")) && !state(c).getBoolean("pending",false))return true;
  if(!state(c).edit().putBoolean("pending",true).commit())return false;
  try{
   if(Build.VERSION.SDK_INT>=33){ArrayList<PackageManager.ComponentEnabledSetting> settings=new ArrayList<>();for(String s:STYLES){int want=!hide&&s.equals(style)?PackageManager.COMPONENT_ENABLED_STATE_ENABLED:PackageManager.COMPONENT_ENABLED_STATE_DISABLED;ComponentName cn=component(c,s);if(pm.getComponentEnabledSetting(cn)!=want)settings.add(new PackageManager.ComponentEnabledSetting(cn,want,PackageManager.DONT_KILL_APP));}if(!settings.isEmpty())pm.setComponentEnabledSettings(settings);}
   else{
    if(!hide)pm.setComponentEnabledSetting(component(c,style),PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP);
    for(String s:STYLES)if(hide||!s.equals(style))pm.setComponentEnabledSetting(component(c,s),PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);
   }
   for(String s:STYLES){
    int actual=pm.getComponentEnabledSetting(component(c,s));
    boolean enabled=actual==PackageManager.COMPONENT_ENABLED_STATE_ENABLED||(actual==PackageManager.COMPONENT_ENABLED_STATE_DEFAULT&&s.equals("original"));
    if(enabled!=(!hide&&s.equals(style)))throw new IllegalStateException("Alias mismatch");
   }
   state(c).edit().putBoolean("pending",false).putBoolean("hidden",hide).putString("last_style",style).apply();return true;
  }catch(Exception e){
   try{pm.setComponentEnabledSetting(component(c,"original"),PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP);}catch(Exception ignored){}
   state(c).edit().putBoolean("hidden",false).putString("mode","original").remove("last_style").putBoolean("pending",true).apply();return false;
  }
 }
 static boolean recover(Context c){
  if(!state(c).getBoolean("pending",false))return true;
  state(c).edit().putString("mode","original").apply();
  return switchTo(c,"original",false);
 }
 static boolean sync(Context c,AppearancePrefs p){
  String style=target(c,p);boolean hide=hidden(c);
  if(hide&&!state(c).getBoolean("tile_added",false))hide=false;
  if(style.equals(state(c).getString("last_style",""))&&hide==hidden(c))return true;
  return switchTo(c,style,hide);
 }
 static boolean select(Context c,AppearancePrefs p,String m){if("candy".equals(m)||"nexus".equals(m))m="original";if(!java.util.Arrays.asList(MODES).contains(m))return false;
 String old=mode(c);state(c).edit().putString("mode",m).apply();
 boolean ok=switchTo(c,target(c,p),hidden(c));if(!ok&&!state(c).getBoolean("pending",false))state(c).edit().putString("mode",old).apply();return ok;}
}
