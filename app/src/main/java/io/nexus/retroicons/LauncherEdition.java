// SPDX-License-Identifier: GPL-3.0-or-later
package io.nexus.retroicons;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import androidx.core.content.FileProvider;
import java.io.*;
import java.security.MessageDigest;
import java.util.Arrays;
final class LauncherEdition {
    static String id(String prefix){
        switch(prefix){
            case "era2007_":return "2007";case "era2010_":return "2010";case "era2012_":return "2012";
            case "era2026_":return "2026";case "erahyper_":return "hyper";case "eramono_":return "mono";
            default:return "";
        }
    }
    static String label(String prefix){
        switch(id(prefix)){case "2007":return "Nexus Glass 2007";case "2010":return "Nexus Leather 2010";case "2012":return "Nexus Steel 2012";case "2026":return "Nexus Prism 2026";case "hyper":return "Nexus Hyper 4";case "mono":return "Nexus Nothing Mono";default:return "Nexus Icon Studio";}
    }
    static int target(String prefix){return 43;}
    static String version(String prefix){return "3.3.1";}
    static String packageId(String prefix){
        String edition=id(prefix);
        if(edition.isEmpty())throw new IllegalArgumentException("Not a plugin");
        return "io.nexus.retroicons.era"+edition;
    }
    static int current(Context c,String prefix){
        if(id(prefix).isEmpty())return 46;
        try{
            String pkg=packageId(prefix);
            android.content.pm.PackageManager pm=c.getPackageManager();
            android.content.pm.PackageInfo p=pm.getPackageInfo(pkg,0);
            if(pm.checkSignatures(c.getPackageName(),pkg)!=android.content.pm.PackageManager.SIGNATURE_MATCH)return -1;
            return p.versionCode;
        }catch(android.content.pm.PackageManager.NameNotFoundException ex){return 0;}
    }
    static boolean installed(Context c,String prefix){return current(c,prefix)>=target(prefix);}
    static void remove(Activity c,String prefix){
        Intent uninstall=new Intent(Intent.ACTION_DELETE,Uri.fromParts("package",packageId(prefix),null));
        c.startActivity(uninstall);
    }
    static boolean canInstall(Context c){return Build.VERSION.SDK_INT<26||c.getPackageManager().canRequestPackageInstalls();}
    static void permission(Activity c){if(Build.VERSION.SDK_INT>=26)c.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+c.getPackageName())));}
    static synchronized File prepare(Context c,String prefix)throws Exception{
        String id=id(prefix);if(id.isEmpty())throw new IllegalArgumentException("Original pack already installed");
        File dir=new File(c.getCacheDir(),"launcher-packs");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cache unavailable");
        File target=new File(dir,id+"-"+target(prefix)+".apk"),temp=new File(dir,id+"-"+target(prefix)+".tmp");
        // Check the expected digest on every reuse; only complete verified packs become installable.
        try(InputStream idx=c.getAssets().open(id+".idx");DataInputStream header=new DataInputStream(idx)){
            byte[] expected=new byte[32];header.readFully(expected);
            if(target.isFile()){
                MessageDigest sha=MessageDigest.getInstance("SHA-256");byte[] b=new byte[32768];
                try(InputStream old=new FileInputStream(target)){int n;while((n=old.read(b))!=-1)sha.update(b,0,n);}
                if(MessageDigest.isEqual(expected,sha.digest()))return target;
                target.delete();
            }
        }
        try(InputStream idx=c.getAssets().open(id+".idx");OutputStream sink=new FileOutputStream(temp)){
            PackWriter.write(idx,name->{
                int res=c.getResources().getIdentifier(prefix+name,"drawable",c.getPackageName());
                if(res==0)throw new IOException("Pack image missing: "+name);
                return c.getResources().openRawResource(res);
            },sink);
        }catch(Exception ex){temp.delete();throw ex;}
        if(!temp.renameTo(target)){temp.delete();throw new IOException("Cannot finalize pack");}
        return target;
    }
    static void install(Activity c,File apk){
        Uri uri=FileProvider.getUriForFile(c,c.getPackageName()+".launcherfiles",apk);
        Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setClipData(ClipData.newRawUri("Nexus launcher pack",uri));
        c.startActivity(i);
    }
}
