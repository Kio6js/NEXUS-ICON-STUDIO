package io.nexus.retroicons;
import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.util.HashMap;
import java.util.Locale;
/** Cached app-only fonts, with script-safe fallback. */
final class FontEngine {
    final Context c;final HashMap<String,Typeface> cache=new HashMap<>();
    FontEngine(Context c){this.c=c;}
    Typeface face(String family,String lang,int style){
        if("auto".equals(family))family="fa".equals(lang)?"shabnam":"system";
        if("system".equals(family))return Typeface.defaultFromStyle(style);
        String key=family+"|"+lang+"|"+style;Typeface old=cache.get(key);if(old!=null)return old;
        boolean bold=(style&Typeface.BOLD)!=0;Typeface t=null;
        try{
            if("custom".equals(family))t=Typeface.createFromFile(new File(c.getFilesDir(),"custom-ui-font"));
            else{
                String file="classic".equals(family)?"LiberationSans-"+(bold?"Bold":"Regular")+".ttf":
                    "google".equals(family)?"GoogleSans-"+(bold?"Bold":"Regular")+".ttf":"Shabnam-Medium.ttf";
                t=Typeface.createFromAsset(c.getAssets(),"fonts/"+file);
            }
            Paint p=new Paint();p.setTypeface(t);
            if("fa".equals(lang)&&!p.hasGlyph("پ")){t=Typeface.createFromAsset(c.getAssets(),"fonts/Shabnam-Medium.ttf");}
            if("ru".equals(lang)&&!p.hasGlyph("Я"))t=Typeface.defaultFromStyle(style);
            if("custom".equals(family)||"shabnam".equals(family)||"fa".equals(lang))t=Typeface.create(t,style);
        }catch(Exception e){t=Typeface.defaultFromStyle(style);}
        cache.put(key,t);return t;
    }
    void applyText(TextView t,String family,String lang){
        int style=t.getTypeface()==null?Typeface.NORMAL:t.getTypeface().getStyle();
        if(!("auto".equals(family)&&!"fa".equals(lang))){
            Typeface chosen=face(family,lang,style);if(t.getTypeface()!=chosen)t.setTypeface(chosen);
        }
        Locale textLocale=Locale.forLanguageTag(lang);
        if(!textLocale.equals(t.getTextLocale()))t.setTextLocale(textLocale);
        if("fa".equals(lang)){
            // Arabic/Persian script needs ascender and descender space; let mixed names
            // and technical IDs select their own paragraph direction.
            t.setIncludeFontPadding(true);
            t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);
            t.setLetterSpacing(0f);
            if(!(t instanceof android.widget.EditText))t.setLineSpacing(0f,1.08f);
        }else{
            t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_LTR);
            if(!(t instanceof android.widget.EditText)&&t.getLineSpacingMultiplier()==1.08f)t.setLineSpacing(0f,1f);
        }
    }
    void apply(View view,String family,String lang){
        if(view instanceof TextView)applyText((TextView)view,family,lang);
        if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++)apply(g.getChildAt(i),family,lang);}
    }
}
