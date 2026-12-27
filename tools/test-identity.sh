#!/bin/bash
set -eu
base=$(cd "$(dirname "$0")/.." && pwd)
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
cp "$base"/app/src/main/java/io/nexus/retroicons/{AdaptiveBrandEngine,ThemeProfile}.java "$d"
cd "$d"
cat >Context.java <<'EOF'
package android.content;
public class Context {
 public SharedPreferences prefs=new SharedPreferences();
 public android.content.pm.PackageManager pm=new android.content.pm.PackageManager();
 public String getPackageName(){return "pkg";}
 public SharedPreferences getSharedPreferences(String k,int i){return prefs;}
 public android.content.pm.PackageManager getPackageManager(){return pm;}
 public Context getResources(){return this;}
 public int getIdentifier(String k,String type,String p){return 1;}
}
EOF
cat >SharedPreferences.java <<'EOF'
package android.content;
public class SharedPreferences extends java.util.HashMap<String,Object>{
 public String getString(String k,String d){return (String)getOrDefault(k,d);}
 public boolean getBoolean(String k,boolean d){return (boolean)getOrDefault(k,d);}
 public SharedPreferences edit(){return this;}
 public SharedPreferences putString(String k,String v){put(k,v);return this;}
 public SharedPreferences putBoolean(String k,boolean v){put(k,v);return this;}
 public SharedPreferences remove(String k){super.remove(k);return this;}
 public void apply(){}
 public boolean commit(){return true;}
}
EOF
echo 'package android.content; public class ComponentName{public String key; public ComponentName(String p,String k){key=k;}}' >ComponentName.java
echo 'package android.os;public class Build{public static class VERSION{public static int SDK_INT=35;}}' >Build.java
cat >PackageManager.java <<'EOF'
package android.content.pm;
import android.content.ComponentName;
import java.util.*;
public class PackageManager{
 public static final int COMPONENT_ENABLED_STATE_ENABLED=1,COMPONENT_ENABLED_STATE_DISABLED=2,COMPONENT_ENABLED_STATE_DEFAULT=0,DONT_KILL_APP=1;
 public Map<String,Integer> states=new HashMap<>(); public boolean fail=false; public int calls=0;
 public static class ComponentEnabledSetting{
  ComponentName c;int value;
  public ComponentEnabledSetting(ComponentName c,int n,int f){this.c=c;value=n;}
 }
 public int getComponentEnabledSetting(ComponentName c){return states.getOrDefault(c.key,0);}
 public void setComponentEnabledSetting(ComponentName c,int v,int f){calls++;if(fail){fail=false;throw new SecurityException();}states.put(c.key,v);}
 public void setComponentEnabledSettings(ArrayList<ComponentEnabledSetting> list){for(ComponentEnabledSetting e:list)setComponentEnabledSetting(e.c,e.value,1);}
}
EOF
cat >Test.java <<'EOF'
package io.nexus.retroicons;
import android.content.*;
import java.util.*;
class StudioPrefs{static String era(Context c){return "eramono_";}}
class AppearancePrefs{ThemeProfile theme=ThemeProfile.NEXUS;
 static ThemeProfile deviceTheme(){return ThemeProfile.VOID;}
 static String valid(String k,String d,String... values){return Arrays.asList(values).contains(k)?k:d;}
}
public class Test{
 public static void main(String[] args){
 for(int sdk:new int[]{23,26,32,33,35,37}){
 android.os.Build.VERSION.SDK_INT=sdk;
 Context c=new Context();AppearancePrefs p=new AppearancePrefs();
 assert AdaptiveBrandEngine.mode(c).equals("original");
 assert AdaptiveBrandEngine.recover(c)&&c.pm.calls==0;
 assert !AdaptiveBrandEngine.switchTo(c,"bogus",false);
 assert !AdaptiveBrandEngine.switchTo(c,"original",true);
 for(String m:AdaptiveBrandEngine.MODES){
 assert AdaptiveBrandEngine.select(c,p,m);
 assert Collections.frequency(c.pm.states.values(),1)==1;
 }
 c.pm.fail=true;
 assert !AdaptiveBrandEngine.select(c,p,"material");
 assert AdaptiveBrandEngine.recover(c);
 assert Collections.frequency(c.pm.states.values(),1)==1;
 assert c.pm.states.get("pkg.LauncherOriginal")==1;
 assert !c.prefs.getBoolean("pending",true);
 System.out.println("PASS simulated SDK "+sdk+" defaults / 9 modes / invalid targets / failed switch recovery");
 }
 }}
EOF
java -jar "$ECJ_JAR" -8 -proc:none -warn:none -d . *.java
java -ea io.nexus.retroicons.Test
