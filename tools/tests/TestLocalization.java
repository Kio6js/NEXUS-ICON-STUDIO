package io.nexus.retroicons;
import android.content.Context;
import java.io.*;
final class TestLocalization {
 static void eq(String got,String expected){if(!expected.equals(got))throw new AssertionError("Expected "+expected+" got "+got);}
 public static void main(String[] args)throws Exception{
  Context c=new Context(new File(args[0]));UiStrings fa=new UiStrings(c,"fa"),ru=new UiStrings(c,"ru"),en=new UiStrings(c,"en");
  eq(fa.get("Nexus Aqua"),"نکسوس آکوا");eq(ru.get("Nexus Void"),"Нексус Войд");eq(fa.get("Choose a theme"),"انتخاب پوسته");
  eq(fa.icon("Camera · uncropped"),"دوربین · بدون برش");eq(ru.icon("Calendar (Settings) · uncropped"),"Календарь (Настройки) · Без обрезки");
  eq(ru.icon("Google Drive iPhone"),"Google Диск · для iPhone");eq(fa.icon("روبیکا Rubika"),"روبیکا");eq(en.icon("Camera · uncropped"),"Camera · uncropped");eq(fa.icon("Hollow Knight"),"Hollow Knight");
  eq(ru.icons(1,"1"),"1 значок");eq(ru.icons(23,"23"),"23 значка");eq(ru.icons(14,"14"),"14 значков");eq(fa.icons(1,"۱"),"۱ آیکون");
  eq(fa.diagnostic("Could not prepare ZIP: Private cache unavailable"),"آماده‌سازی ZIP ناموفق بود: حافظه موقت خصوصی در دسترس نیست");
  eq(UiStrings.searchKey("  كيبورد‌ "), "کیبورد");
  eq(UiStrings.searchKey("کِي‌بورد ١۲3"),"کیبورد 123");
  if(!UiStrings.matches("صفحه‌کلید iOS","صفحه کلید"))throw new AssertionError("Persian half-space search");
  if(!UiStrings.matches("گوشی ۱۲۳","123"))throw new AssertionError("Persian digits");
  eq(fa.icon("Hitman Sniper"),"هیتمن اسنایپر");eq(ru.icon("OPPO Calendar"),"Календарь OPPO");
  eq(ru.fmt("Automatic · %s",ru.get("Nexus Silk")),"Авто · Нексус Силк");
  int faChanged=0,ruChanged=0,all=0;
  try(BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(args[1]),"UTF-8"))){for(String label;(label=r.readLine())!=null;){all++;if(!label.equals(fa.icon(label)))faChanged++;if(!label.equals(ru.icon(label)))ruChanged++;}}
  System.out.println("Catalog presentation: "+faChanged+" Persian and "+ruChanged+" Russian labels differ from originals, across "+all+" entries; proper names deliberately preserved.");
  System.out.println("PASS: active translator, localized stock labels/variants, Cyrillic plurals, diagnostics, Persian search, brand preservation.");
 }
}
