package io.nexus.retroicons;
import java.util.*;
final class TestThemeProfile{
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static double linear(int c){double s=c/255.0;return s<=.04045?s/12.92:Math.pow((s+.055)/1.055,2.4);}
 static double lum(int c){return .2126*linear((c>>>16)&255)+.7152*linear((c>>>8)&255)+.0722*linear(c&255);}
 static double contrast(int a,int b){double x=lum(a),y=lum(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
 static void pair(int a,int b,String context){check(contrast(a,b)>=4.5,context+" "+contrast(a,b));}
 public static void main(String[] args){
  check(ThemeProfile.values().length==6,"six skins");
  check(ThemeProfile.migrate("candy",false)==ThemeProfile.NEXUS,"retired Candy migration");
  check(ThemeProfile.migrate(null,true)==ThemeProfile.STEEL,"legacy classic");
  check(ThemeProfile.migrate(null,false)==ThemeProfile.MATERIAL,"legacy material");
  check(ThemeProfile.migrate("unknown",false)==ThemeProfile.MATERIAL,"fallback");
  Set<String> ids=new HashSet<>();
  for(ThemeProfile t:ThemeProfile.values()){
   check(ids.add(t.id),"unique ID");check(ThemeProfile.from(t.id,ThemeProfile.STEEL)==t,"roundtrip "+t.id);
   if(t.isNew())for(boolean dark:new boolean[]{false,true}){
    int[] p=t.palette(dark,true);
    pair(p[2],p[0],t.id+" foreground/background");pair(p[2],p[1],t.id+" foreground/surface");
    pair(p[3],p[1],t.id+" secondary/surface");pair(p[4],p[0],t.id+" primary/background");
    pair(p[4],p[5],t.id+" primary button");pair(p[6],p[7],t.id+" selected card");pair(p[2],p[10],t.id+" dialog");
   }
  }
  check(ThemeProfile.VOID.palette(true,true)[0]==0xff000000,"OLED true black");
  check(ThemeProfile.VOID.palette(true,false)[0]!=0xff000000,"graphite");
  System.out.println("PASS: 6 theme IDs, 1.8 migration, eight light/dark palettes, semantic text contrast >= 4.5:1, OLED option.");
 }
}
