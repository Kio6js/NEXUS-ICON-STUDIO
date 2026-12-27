#!/bin/bash
set -eu
root=$(cd "$(dirname "$0")/.." && pwd)
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
cp "$root/app/src/main/java/io/nexus/retroicons/StudioPrefs.java" "$dir"
cd "$dir"
cat >Context.java <<'EOF'
package android.content;
public class Context{public SharedPreferences s=new SharedPreferences();public SharedPreferences getSharedPreferences(String k,int m){return s;}}
EOF
cat >SharedPreferences.java <<'EOF'
package android.content;
public class SharedPreferences extends java.util.HashMap<String,Object>{
 public String getString(String k,String d){return (String)getOrDefault(k,d);}
 public int getInt(String k,int d){return (int)getOrDefault(k,d);}
 public boolean getBoolean(String k,boolean d){return (boolean)getOrDefault(k,d);}
 public SharedPreferences edit(){return this;}
 public SharedPreferences putString(String k,String v){put(k,v);return this;}
 public SharedPreferences putInt(String k,int v){put(k,v);return this;}
 public SharedPreferences putBoolean(String k,boolean v){put(k,v);return this;}
 public SharedPreferences remove(String k){super.remove(k);return this;}
 public void apply(){}
}
EOF
echo 'package android.os; public class Build {public static class VERSION{public static int SDK_INT=35;}}' >Build.java
echo 'package org.json; public class JSONException extends Exception{}' >JSONException.java
cat >JSONObject.java <<'EOF'
package org.json;
public class JSONObject extends java.util.HashMap<String,Object>{
 public boolean has(String k){return containsKey(k);}
 public String optString(String k){return (String)getOrDefault(k,"");}
 public boolean optBoolean(String k){return (boolean)getOrDefault(k,false);}
 public int optInt(String k,int d){return (int)getOrDefault(k,d);}
}
EOF
cat >Test.java <<'EOF'
package io.nexus.retroicons;
import android.content.*;
class PerformanceLab {static int thermal(Context c){return 0;}}
class AppearancePrefs{boolean isSteel(){return false;}static String valid(String s,String f,String... vals){return java.util.Arrays.asList(vals).contains(s)?s:f;}}
class AdaptiveBrandEngine{static String[] MODES={"auto"};static SharedPreferences state(Context c){return c.s;}static String mode(Context c){return "auto";}}
public class Test{
 public static void main(String[] args)throws Exception{
 int n=0;
 for(String e:new String[]{"","era2007_","era2010_","era2012_","era2026_","erahyper_","eramono_"})
 for(String s:new String[]{"aurora","wall","night"})
 for(String grid:new String[]{"4×6","5×6","5×7"})
 for(boolean hide:new boolean[]{true,false}){
 Context c=new Context(); c.s.putString("era",e).putString("sky",s).putString("grid211",grid).putBoolean("hide_duplicates",hide).putInt("preview_size",19);
 org.json.JSONObject profile=StudioPrefs.exportProfile(c);c.s.clear();StudioPrefs.importProfile(c,profile);
 if(!profile.equals(StudioPrefs.exportProfile(c))||!e.equals(c.s.get("era"))||!s.equals(c.s.get("sky"))||!grid.equals(c.s.get("grid211"))||hide!=c.s.getBoolean("hide_duplicates",!hide)||c.s.getInt("preview_size",0)!=19)throw new AssertionError();
 profile.put("era","unknown");StudioPrefs.importProfile(c,profile);if(!StudioPrefs.era(c).equals(""))throw new AssertionError();n++;
 }
 Context migrated=new Context();org.json.JSONObject old=new org.json.JSONObject();old.put("sky","candy");old.put("personality","sweet");StudioPrefs.importProfile(migrated,old);if("candy".equals(migrated.s.get("sky"))||"sweet".equals(migrated.s.get("personality")))throw new AssertionError("Candy migration");
 System.out.println("PASS "+n+" profile round trips and invalid era fallback");
 }
}
EOF
java -jar "$ECJ_JAR" -8 -proc:none -warn:none -d . *.java
java io.nexus.retroicons.Test
