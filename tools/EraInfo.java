package io.nexus.era;
public class EraInfo extends android.app.Activity {
 @Override public void onCreate(android.os.Bundle state){
  super.onCreate(state);
  String lang=java.util.Locale.getDefault().getLanguage();
  android.widget.TextView info=new android.widget.TextView(this);
  info.setGravity(android.view.Gravity.CENTER);
  info.setTextSize(19);
  info.setPadding(48,48,48,48);
  info.setText(getApplicationInfo().loadLabel(getPackageManager())+"\n\n"+("fa".equals(lang)?"این پک را از تنظیمات آیکون لانچر انتخاب کن.":"ru".equals(lang)?"Выберите этот набор значков в настройках лаунчера.":"Select this icon pack in your launcher settings."));
  setContentView(info);
 }
}
