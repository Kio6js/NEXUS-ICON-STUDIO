package io.nexus.retroicons;

import java.util.Locale;
/** Offline identification from Android-reported public brand, manufacturer, and model strings. */
final class DeviceTheme {
    private static String normalize(String s){return s==null?"":s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+"," ").trim();}
    private static boolean named(String s,String name){return s.equals(name)||s.startsWith(name+" ");}
    private static ThemeProfile identify(String s){
        if(named(s,"nothing")||named(s,"cmf")||named(s,"cmf by nothing"))return ThemeProfile.VOID;
        if(named(s,"xiaomi")||named(s,"redmi")||named(s,"poco")||named(s,"pocophone"))return ThemeProfile.SILK;
        if(named(s,"oppo")||named(s,"realme")||named(s,"oneplus")||named(s,"one plus")||named(s,"oplus"))return ThemeProfile.AQUA;
        if(named(s,"google")||named(s,"pixel")||named(s,"samsung")||named(s,"motorola")||named(s,"sony")||named(s,"asus")||named(s,"vivo")||named(s,"iqoo")||named(s,"huawei")||named(s,"honor")||named(s,"nokia")||named(s,"hmd")||named(s,"lenovo"))return ThemeProfile.MATERIAL;
        return null;
    }
    static ThemeProfile detect(String manufacturer,String brand,String model){
        // Marketing brand wins over ODM/manufacturer; model only fills unknown identities.
        ThemeProfile t=identify(normalize(brand));if(t!=null)return t;
        t=identify(normalize(manufacturer));if(t!=null)return t;
        t=identify(normalize(model));return t==null?ThemeProfile.MATERIAL:t;
    }
    static boolean defaultAuto(boolean hasAuto,boolean savedAuto,boolean hasPriorTheme){return hasAuto?savedAuto:!hasPriorTheme;}
}
