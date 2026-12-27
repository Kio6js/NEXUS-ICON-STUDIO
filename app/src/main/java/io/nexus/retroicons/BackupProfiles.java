package io.nexus.retroicons;

import java.util.*;

/** Brand-family filtering of artwork, not an inventory of installed device apps. */
final class BackupProfiles {
    static final class Profile {
        final String id,label;
        Profile(String id,String label){this.id=id;this.label=label;}
        boolean includes(String name,String category){
            if("all".equals(id))return true;
            String owners=owners(name,category);
            return owners.isEmpty()||Arrays.asList(owners.split(",")).contains(id);
        }
    }
    private static final List<Profile> PROFILES=Collections.unmodifiableList(Arrays.asList(
        new Profile("nothing","Nothing / CMF"),new Profile("samsung","Samsung"),
        new Profile("xiaomi","Xiaomi / Redmi / POCO"),new Profile("oneplus","OnePlus"),
        new Profile("oppo","OPPO"),new Profile("realme","realme"),new Profile("vivo","vivo / iQOO"),
        new Profile("pixel","Google Pixel"),new Profile("motorola","Motorola"),
        new Profile("sony","Sony"),new Profile("huawei","Huawei"),new Profile("honor","HONOR"),
        new Profile("asus","ASUS"),new Profile("hmd","Nokia / HMD"),new Profile("lg","LG"),
        new Profile("universal","Universal (other brands)"),new Profile("all","Full collection")
    ));
    static List<Profile> profiles(){return PROFILES;}
    static Profile byId(String id){for(Profile p:PROFILES)if(p.id.equals(id))return p;return PROFILES.get(PROFILES.size()-2);}
    static String owners(String name,String category){
        if("ic_device_glyph".equals(name)||"ic_retro_space".equals(name))return "nothing";
        switch(category){
            case "Samsung":return "samsung";
            case "Xiaomi & Redmi":return "xiaomi";
            case "Vivo":return "vivo";
            case "OnePlus OPPO Realme":
                if(name.endsWith("_oneplus_gallery")||name.endsWith("_oneplus_health"))return "oneplus";
                if(name.endsWith("_oppo_gallery")||name.endsWith("_oppo_music")||name.endsWith("_oppo_app_market")||name.endsWith("_oppo_browser"))return "oppo,realme";
                return "oneplus,oppo,realme";
            default:return "";
        }
    }
    static Profile detect(String manufacturer,String brand,String model){
        String x=(manufacturer+" "+brand+" "+model).toLowerCase(Locale.ROOT);
        if(x.contains("nothing")||x.contains("cmf"))return byId("nothing");
        if(x.contains("samsung"))return byId("samsung");
        if(x.contains("xiaomi")||x.contains("redmi")||x.contains("poco"))return byId("xiaomi");
        if(x.contains("oneplus"))return byId("oneplus");
        if(x.contains("realme"))return byId("realme");
        if(x.contains("oppo"))return byId("oppo");
        if(x.contains("vivo")||x.contains("iqoo"))return byId("vivo");
        if(x.contains("google")||x.contains("pixel"))return byId("pixel");
        if(x.contains("motorola")||x.contains("moto"))return byId("motorola");
        if(x.contains("sony")||x.contains("xperia"))return byId("sony");
        if(x.contains("honor"))return byId("honor");
        if(x.contains("huawei"))return byId("huawei");
        if(x.contains("asus"))return byId("asus");
        if(x.contains("nokia")||x.contains("hmd"))return byId("hmd");
        if(x.contains("lge")||x.matches(".*\\blg\\b.*"))return byId("lg");
        return byId("universal");
    }
}
