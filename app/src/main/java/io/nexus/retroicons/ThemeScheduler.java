package io.nexus.retroicons;
import android.content.Context;
/** Foreground-only day/night style selection; no alarms or background service. */
final class ThemeScheduler {
 static boolean apply(Context c){
  if(!StudioPrefs.store(c).getBoolean("theme_schedule",false))return false;
  AppearancePrefs p=AppearancePrefs.load(c);
  ThemeProfile wanted=ThemeProfile.from(StudioPrefs.get(c,StudioPrefs.scheduledDark()?"night_theme":"day_theme",StudioPrefs.scheduledDark()?"void":"nexus"),ThemeProfile.NEXUS);
  if(!p.autoTheme&&p.theme==wanted)return false;
  p.autoTheme=false;p.theme=wanted;p.save(c);return true;
 }
}
