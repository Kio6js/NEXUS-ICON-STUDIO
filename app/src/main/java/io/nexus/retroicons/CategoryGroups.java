package io.nexus.retroicons;
import java.util.*;
/** Stable catalog IDs remain unchanged; display names and virtual categories are UI only. */
final class CategoryGroups {
    static final String ALL="All", FAVORITES="@favorites", NEW="@new";
    static final String[][] GROUPS={
        {"","All",FAVORITES,NEW},
        {"Gaming","Games","Game ports","Emulators","Nintendo emulators","Arcade emulators"},
        {"Power tools","Shizuku & companion","Root tools","Professional tools","Developer tools"},
        {"Connectivity","Telegram clients","VPN & proxy","Privacy & network"},
        {"Collections","Borealis 2000","Aurora 4000","Phone","Tablet","Third-party","Global","Iranian apps","Media & creative","Retro additions","Device additions","Archive extras"},
        {"Device brands","Samsung","Xiaomi & Redmi","OnePlus OPPO Realme","Vivo"}
    };
    static boolean supports(String prefix,String id){
        return id!=null && (prefix.isEmpty() || (!id.startsWith("ic_aurora_") && !id.startsWith("ic_borealis_")));
    }
    static boolean known(String id){for(String[] group:GROUPS)for(int i=1;i<group.length;i++)if(group[i].equals(id))return true;return false;}
    static String title(String id){switch(id){case ALL:return "All icons";case FAVORITES:return "Favorites";case NEW:return "What's new";case "OnePlus OPPO Realme":return "OnePlus, OPPO & realme";default:return id;}}
    static boolean matches(String filter,String category,String id,Set<String> fav){
        return ALL.equals(filter)||FAVORITES.equals(filter)&&fav.contains(id)||NEW.equals(filter)&&id.startsWith("ic_borealis_")||filter.equals(category);
    }
}
