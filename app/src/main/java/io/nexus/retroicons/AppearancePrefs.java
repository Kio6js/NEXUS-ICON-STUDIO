package io.nexus.retroicons;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;
import android.os.LocaleList;
import java.util.Locale;
import org.json.JSONObject;

/** Stable settings keys; appearance changes never change launcher mappings. */
final class AppearancePrefs {
    ThemeProfile theme=ThemeProfile.STEEL;
    boolean autoTheme=true;
    static ThemeProfile deviceTheme(){return DeviceTheme.detect(Build.MANUFACTURER,Build.BRAND,Build.MODEL);}
    void resolveTheme(){if(autoTheme)theme=deviceTheme();}
    void chooseTheme(ThemeProfile t){autoTheme=false;theme=t;}
    static AppearancePrefs defaults(){AppearancePrefs a=new AppearancePrefs();a.resolveTheme();a.motion="theme";return a;}
    boolean playful=true,pureBlack=true,dotMatrix=true,signalRed=true,monoPreview=false,haptic=false;
    boolean isSteel(){return theme==ThemeProfile.STEEL;}
    String resolvedMotion(){return "theme".equals(motion)?theme.motion:motion;}
    boolean monoGallery(){return theme==ThemeProfile.VOID&&monoPreview;}
    String font="auto", lang="system", mode="system", accent="dynamic", motion="swing", density="comfortable", shape="original", splash="studio";
    static SharedPreferences store(Context c){return c.getSharedPreferences("nexus_appearance",0);}
    static String valid(String v,String fallback,String... choices){for(String x:choices)if(x.equals(v))return v;return fallback;}
    static AppearancePrefs load(Context c){
        SharedPreferences p=store(c);AppearancePrefs a=new AppearancePrefs();
        a.theme=ThemeProfile.migrate(p.getString("theme",null),p.getBoolean("classic",true));
        a.autoTheme=DeviceTheme.defaultAuto(p.contains("auto_theme"),p.getBoolean("auto_theme",true),p.contains("theme")||p.contains("classic"));if(!p.contains("auto_theme")&&!p.contains("theme")&&!p.contains("classic")){a.autoTheme=false;a.theme=ThemeProfile.NEXUS;}a.resolveTheme();
        a.playful=p.getBoolean("playful",true);a.pureBlack=p.getBoolean("void_black",true);a.dotMatrix=p.getBoolean("void_dots",true);a.signalRed=p.getBoolean("void_signal",true);a.monoPreview=p.getBoolean("void_mono",false);a.haptic=p.getBoolean("haptic",false);
        a.font=valid(p.getString("font","auto"),"auto","auto","system","classic","google","shabnam","custom");
        a.lang=valid(p.getString("language","system"),"system","system","en","fa","ru");
        if(Build.VERSION.SDK_INT>=33){
            android.app.LocaleManager lm=c.getSystemService(android.app.LocaleManager.class);
            if(lm!=null){LocaleList ls=lm.getApplicationLocales();a.lang=ls.isEmpty()?"system":valid(ls.get(0).getLanguage(),"system","en","fa","ru");}
        }
        a.mode=valid(p.getString("color_mode","system"),"system","system","light","dark","schedule");
        a.accent=valid(p.getString("accent","dynamic"),"dynamic","dynamic","blue","green","purple","orange","rose","mono");
        a.motion=valid(p.getString("motion",a.autoTheme?"theme":"swing"),"swing","theme","swing","smooth","classic","flow","signal","off");
        a.density=valid(p.getString("density","comfortable"),"comfortable","compact","comfortable","large");
        a.shape=valid(p.getString("shape","original"),"original","original","round","rounded");
        a.splash=valid(p.getString("splash","studio"),"studio","studio","minimal","off");
        return a;
    }
    AppearancePrefs copy(){AppearancePrefs a=new AppearancePrefs();a.theme=theme;a.autoTheme=autoTheme;a.playful=playful;a.pureBlack=pureBlack;a.dotMatrix=dotMatrix;a.signalRed=signalRed;a.monoPreview=monoPreview;a.haptic=haptic;a.font=font;a.lang=lang;a.mode=mode;a.accent=accent;a.motion=motion;a.density=density;a.shape=shape;a.splash=splash;return a;}
    void save(Context c){
        resolveTheme();store(c).edit().putBoolean("auto_theme",autoTheme).putBoolean("classic",isSteel()).putString("theme",theme.id).putBoolean("playful",playful).putBoolean("void_black",pureBlack).putBoolean("void_dots",dotMatrix).putBoolean("void_signal",signalRed).putBoolean("void_mono",monoPreview).putBoolean("haptic",haptic).putString("font",font).putString("language",lang).putString("color_mode",mode)
            .putString("accent",accent).putString("motion",motion).putString("density",density).putString("shape",shape).putString("splash",splash).apply();
    }
    static Context configured(Context base){
        AppearancePrefs a=load(base);Configuration config=new Configuration(base.getResources().getConfiguration());
        if(!"system".equals(a.mode))config.uiMode=(config.uiMode&~Configuration.UI_MODE_NIGHT_MASK)|(("dark".equals(a.mode)||"schedule".equals(a.mode)&&StudioPrefs.scheduledDark())?Configuration.UI_MODE_NIGHT_YES:Configuration.UI_MODE_NIGHT_NO);
        if(!"system".equals(a.lang)){Locale l=Locale.forLanguageTag(a.lang);config.setLocale(l);config.setLayoutDirection(l);}
        return base.createConfigurationContext(config);
    }
    static String language(Context c){
        Locale l=Build.VERSION.SDK_INT>=24?c.getResources().getConfiguration().getLocales().get(0):c.getResources().getConfiguration().locale;
        return valid(l.getLanguage(),"en","en","fa","ru");
    }
    JSONObject json() throws Exception{
        JSONObject o=new JSONObject();o.put("schema",3);o.put("theme",theme.id);o.put("auto_theme",autoTheme);o.put("playful",playful);o.put("void_black",pureBlack);o.put("void_dots",dotMatrix);o.put("void_signal",signalRed);o.put("void_mono",monoPreview);o.put("haptic",haptic);o.put("font",font);o.put("language",lang);o.put("color_mode",mode);o.put("accent",accent);o.put("motion",motion);o.put("density",density);o.put("shape",shape);o.put("splash",splash);return o;
    }
    static AppearancePrefs parse(JSONObject o) throws Exception{
        if(o.optInt("schema")!=1&&o.optInt("schema")!=2&&o.optInt("schema")!=3)throw new IllegalArgumentException("Invalid profile");
        AppearancePrefs a=new AppearancePrefs();a.theme=ThemeProfile.from(o.optString("theme"),ThemeProfile.STEEL);a.autoTheme=o.optBoolean("auto_theme",false);a.resolveTheme();a.playful=o.optBoolean("playful",true);a.pureBlack=o.optBoolean("void_black",true);a.dotMatrix=o.optBoolean("void_dots",true);a.signalRed=o.optBoolean("void_signal",true);a.monoPreview=o.optBoolean("void_mono",false);a.haptic=o.optBoolean("haptic",false);
        a.font=valid(o.optString("font"),"auto","auto","system","classic","google","shabnam","custom");
        a.lang=valid(o.optString("language"),"system","system","en","fa","ru");a.mode=valid(o.optString("color_mode"),"system","system","light","dark","schedule");
        a.accent=valid(o.optString("accent"),"dynamic","dynamic","blue","green","purple","orange","rose","mono");
        a.motion=valid(o.optString("motion"),"swing","theme","swing","smooth","classic","flow","signal","off");a.density=valid(o.optString("density"),"comfortable","compact","comfortable","large");
        a.shape=valid(o.optString("shape"),"original","original","round","rounded");a.splash=valid(o.optString("splash"),"studio","studio","minimal","off");return a;
    }
    void preset(String p){
        autoTheme=false;
        if("classic".equals(p)){theme=ThemeProfile.STEEL;font="classic";mode="system";accent="dynamic";motion="swing";density="comfortable";shape="original";splash="studio";}
        if("pixel".equals(p)){theme=ThemeProfile.MATERIAL;font="google";mode="system";accent="dynamic";motion="smooth";density="comfortable";shape="rounded";splash="minimal";}
        if("midnight".equals(p)){theme=ThemeProfile.MATERIAL;font="google";mode="dark";accent="mono";motion="smooth";density="compact";shape="original";splash="minimal";}
        if("persian".equals(p)){theme=ThemeProfile.MATERIAL;font="shabnam";lang="fa";mode="system";accent="green";motion="smooth";density="comfortable";shape="original";splash="studio";}
    }
    int accentColor(){switch(accent){case "blue":return 0xff5078d5;case "green":return 0xff3f986d;case "purple":return 0xff8966ce;case "orange":return 0xffc77538;case "rose":return 0xffc65b84;case "mono":return 0xff82878e;default:return 0;}}
}
