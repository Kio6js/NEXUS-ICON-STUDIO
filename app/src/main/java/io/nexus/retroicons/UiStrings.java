package io.nexus.retroicons;
import android.content.Context;
import java.io.*;
import java.util.*;
/** UI locale is independent of package/component IDs and original export names. */
final class UiStrings {
    private final String language;
    private final HashMap<String,String> words=new HashMap<>();
    private static final String[] ERROR_PREFIXES={"Could not prepare ZIP:","Save failed. Try another location; check for an incomplete file.","Missing icon resource:","PNG encoding failed:","Cannot decode","Could not load the icon catalog:","Export failed:"};
    private static final String[] VARIANTS={"iTunes Artwork 2x","iTunes Artwork","Definitive Edition","Anniversary Edition","uncropped","iPhone","iPad","Dev","Beta","Preview","2x"};
    UiStrings(Context c,String lang){
        language=lang;if("en".equals(lang))return;
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getAssets().open("translations.tsv"),"UTF-8"))){
            for(String line;(line=r.readLine())!=null;){String[] a=line.split("\\|",-1);if(a.length==3)words.put(a[0].replace("\\n","\n"),a["fa".equals(lang)?1:2].replace("\\n","\n"));}
        }catch(IOException ignored){}
    }
    String get(String s){if(s==null)return "";String t=words.get(s);return t==null?s:t;}
    String fmt(String pattern,Object... args){return String.format(Locale.forLanguageTag(language),get(pattern),args);}
    String language(){return language;}
    String icons(int n,String number){
        if("ru".equals(language)){int u=n%10,h=n%100;if(u==1&&h!=11)return fmt("%s icon",number);if(u>=2&&u<=4&&(h<12||h>14))return fmt("%s icons (few)",number);}
        return fmt(n==1?"%s icon":"%s icons",number);
    }
    String diagnostic(String value){String t=get(value);if(!t.equals(value)||value==null)return t;
        for(String p:ERROR_PREFIXES)if(value.startsWith(p)){String rest=value.substring(p.length()).trim();return get(p)+(rest.isEmpty()?"":" "+diagnostic(rest));}
        return value;
    }
    // Localize stock icon names and common variant suffixes. Preserve proper names and technical labels.
    String icon(String value){
        if("en".equals(language)||value==null)return value;
        String t=words.get("icon:"+value);if(t!=null)return t;
        int dot=value.lastIndexOf(" · ");if(dot>0){String variant=words.get("label:"+value.substring(dot+3));if(variant!=null)return icon(value.substring(0,dot))+" · "+variant;}
        int par=value.lastIndexOf(" (");if(par>0&&value.endsWith(")")){String variant=words.get("label:"+value.substring(par+2,value.length()-1));if(variant!=null)return icon(value.substring(0,par))+" ("+variant+")";}
        for(String v:VARIANTS){String suffix=" "+v;if(value.endsWith(suffix)&&value.length()>suffix.length()){
            if("iTunes Artwork 2x".equals(v))return icon(value.substring(0,value.length()-suffix.length()))+" · "+get("label:iTunes Artwork")+" "+get("label:2x");
            return icon(value.substring(0,value.length()-suffix.length()))+" · "+get("label:"+v);
        }}
        // Iranian app names are already bilingual in the catalog; use the supplied local label in Persian.
        if("fa".equals(language)&&!value.isEmpty()&&value.charAt(0)>=0x0600&&value.charAt(0)<=0x06ff){
            int i=0;while(i<value.length()&&!(value.charAt(i)>='A'&&value.charAt(i)<='Z')&&!(value.charAt(i)>='a'&&value.charAt(i)<='z'))i++;
            if(i>0&&i<value.length())return value.substring(0,i).trim();
        }
        return value;
    }
    /** Normalize spelling/keyboard variants without altering the exported component identifiers. */
    static String searchKey(String value){
        if(value==null)return "";
        String normalized=java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        StringBuilder out=new StringBuilder(normalized.length());
        for(int i=0;i<normalized.length();i++){
            char ch=normalized.charAt(i);
            if(ch=='\u064a'||ch=='\u0649')ch='\u06cc';
            if(ch=='\u0643')ch='\u06a9';
            if(ch>='\u06f0'&&ch<='\u06f9')ch=(char)('0'+ch-'\u06f0');
            if(ch>='\u0660'&&ch<='\u0669')ch=(char)('0'+ch-'\u0660');
            if(ch=='\u0640'||ch=='\u200c'||ch=='\u200d'||ch=='\u200e'||ch=='\u200f'||(ch>='\u064b'&&ch<='\u065f')||ch=='\u0670')continue;
            if(Character.isWhitespace(ch)||Character.isSpaceChar(ch)){
                if(out.length()>0&&out.charAt(out.length()-1)!=' ')out.append(' ');
            }else out.append(ch);
        }
        return out.toString().trim();
    }
    static String compactKey(String normalized){return normalized.replace(" ","");}
    static boolean searchMatches(String normalized,String compact,String query,String compactQuery){
        return query.isEmpty()||normalized.contains(query)||(!compactQuery.isEmpty()&&compact.contains(compactQuery));
    }
    static boolean matches(String value,String query){
        String key=searchKey(value);return searchMatches(key,compactKey(key),query,compactKey(query));
    }
}
