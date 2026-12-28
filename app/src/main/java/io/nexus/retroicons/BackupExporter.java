package io.nexus.retroicons;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.TypedValue;
import android.util.Xml;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlSerializer;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Process-local job, no Activity reference. A verified cache ZIP precedes the SAF save. */
final class BackupExporter {
    enum Phase {PREPARING, READY, PICKING, SAVING, DONE, FAILED, CANCELLED}
    static final class Job {
        final BackupProfiles.Profile profile;final boolean png;final String filename;
        volatile Phase phase=Phase.PREPARING;
        volatile String status="Preparing archive…";
        volatile int entriesDone,entriesTotal,included;
        volatile long fileBytes,copyBytes;
        volatile boolean cancelled,readbackVerified,restored;
        volatile File temp;
        Job(BackupProfiles.Profile p,boolean png){profile=p;this.png=png;filename="Nexus_Retro_2.0_Alpha_Backup_"+p.id+"_"+(png?"PNG":"WebP")+".zip";}
        void check()throws InterruptedIOException {if(cancelled||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelled");}
        boolean busy(){return phase==Phase.PREPARING||phase==Phase.PICKING||phase==Phase.SAVING;}
    }
    private static final ExecutorService executor=Executors.newSingleThreadExecutor();
    private static volatile Job current;
    static Job current(){return current;}
    static synchronized boolean prepare(Context ctx,BackupProfiles.Profile profile,boolean png){
        if(current!=null&&current.busy())return false;
        if(current!=null)delete(current);
        final Job job=new Job(profile,png);current=job;
        final Context app=ctx.getApplicationContext();executor.execute(()->build(app,job));return true;
    }
    static synchronized String beginPicker(){
        Job j=current;if(j==null||j.phase!=Phase.READY||j.temp==null||!j.temp.isFile())return null;
        j.status="Choose a ZIP destination";j.phase=Phase.PICKING;return j.filename;
    }
    static synchronized void pickerCancelled(){
        Job j=current;if(j!=null&&j.phase==Phase.PICKING){j.status="Archive ready. Choose where to save it.";j.phase=Phase.READY;}
    }
    static synchronized boolean save(Context ctx,Uri uri){
        Job j=current;if(j==null||j.phase!=Phase.PICKING||j.temp==null||!j.temp.isFile())return false;
        j.status="Saving ZIP to selected location…";j.copyBytes=0;j.phase=Phase.SAVING;
        Context app=ctx.getApplicationContext();executor.execute(()->copy(app,j,uri));return true;
    }
    static synchronized void cancel(){
        Job j=current;if(j==null)return;
        if(j.phase==Phase.PREPARING){j.cancelled=true;j.status="Cancelling…";}
        else if(j.phase==Phase.READY){j.cancelled=true;delete(j);j.status="Prepared archive discarded";j.phase=Phase.CANCELLED;}
    }
    static synchronized void restorePrepared(Context c,String name,String profile,boolean png,int count,long size,boolean picker){
        if(current!=null||name==null||!name.matches("nexus_backup_[A-Za-z0-9_-]+[.]zip"))return;
        try{
            File dir=new File(c.getCacheDir(),"backuping").getCanonicalFile(),file=new File(dir,name).getCanonicalFile();
            if(!dir.equals(file.getParentFile())||!file.isFile()||file.length()!=size||count<1||size<1)return;
            Job j=new Job(BackupProfiles.byId(profile),png);j.temp=file;j.fileBytes=size;j.included=count;j.restored=true;
            j.status="Prepared ZIP recovered. Verify again on save.";j.phase=picker?Phase.PICKING:Phase.READY;current=j;
        }catch(IOException ignored){}
    }
    static synchronized void clearFinished(){
        Job j=current;if(j!=null&&!j.busy()&&j.phase!=Phase.READY){delete(j);current=null;}
    }
    private static void delete(Job j){File f=j.temp;if(f!=null){f.delete();j.temp=null;}}
    private static String readAsset(Context c,String name)throws IOException{
        try(InputStream in=c.getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){BackupArchive.transfer(in,out);return out.toString("UTF-8");}
    }
    private static void cleanOld(File cache){
        File[] old=cache.listFiles((dir,name)->name.startsWith("nexus_backup_")&&name.endsWith(".zip"));
        if(old!=null)for(File f:old)if(System.currentTimeMillis()-f.lastModified()>12L*60*60*1000)f.delete();
    }
    private static void build(Context c,Job j){
        try{
            File dir=new File(c.getCacheDir(),"backuping");if(!dir.exists()&&!dir.mkdirs())throw new IOException("Private cache unavailable");
            cleanOld(dir);j.temp=File.createTempFile("nexus_backup_",".zip",dir);
            String selectedEra=StudioPrefs.era(c);boolean mi=selectedEra.equals("erahyper_");JSONArray source=new JSONArray(readAsset(c,mi?"hyper_catalog.json":"catalog.json"));JSONArray catalog=new JSONArray();
            Set<String> included=new HashSet<>();List<BackupArchive.Entry> entries=new ArrayList<>();int shared=0;
            for(int i=0;i<source.length();i++){
                j.check();JSONObject record=source.getJSONObject(i);String id=record.getString("name"),category=record.getString("category");
                if(!CategoryGroups.supports(selectedEra,id)||!j.profile.includes(id,category))continue;
                if(!id.matches("[a-z0-9_]+")||!included.add(id))throw new IOException("Invalid or duplicate resource name");
                if(BackupProfiles.owners(id,category).isEmpty())shared++;
                int resource=c.getResources().getIdentifier(selectedEra+id,"drawable",c.getPackageName());
                if(resource==0)throw new IOException("Missing icon resource: "+id);
                TypedValue value=new TypedValue();c.getResources().getValue(resource,value,true);
                String path=value.string==null?"":value.string.toString();String ext=path.endsWith(".webp")?".webp":path.endsWith(".png")?".png":"";
                if(!j.png&&ext.isEmpty())throw new IOException("Unsupported original icon format");
                String file="icons/"+id+(j.png?".png":ext);
                JSONObject copy=new JSONObject(record.toString());copy.put("file",file);catalog.put(copy);
                if(j.png)entries.add(new BackupArchive.Entry(file,out->{
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inScaled=false;
                    Bitmap bitmap=BitmapFactory.decodeResource(c.getResources(),resource,opts);
                    if(bitmap==null)throw new IOException("Cannot decode "+id);
                    try{if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG encoding failed: "+id);}finally{bitmap.recycle();}
                }));
                else entries.add(new BackupArchive.Entry(file,out->{try(InputStream in=c.getResources().openRawResource(resource)){BackupArchive.transfer(in,out);}}));
            }
            if(included.isEmpty())throw new IOException("Empty backup selection");
            j.included=included.size();
            JSONObject pkgs=new JSONObject(readAsset(c,mi?"hyper_packages.json":"packages.json")), filtered=new JSONObject();
            Iterator<String> keys=pkgs.keys();while(keys.hasNext()){String key=keys.next(),id=pkgs.optString(key);if(included.contains(id))filtered.put(key,id);}
            StringWriter xml=new StringWriter();XmlSerializer serializer=Xml.newSerializer();serializer.setOutput(xml);serializer.startDocument("UTF-8",true);serializer.startTag(null,"resources");
            int mapped=0;
            try(InputStream in=c.getAssets().open(mi?"hyper_filter.xml":"appfilter.xml")){
                XmlPullParser parser=Xml.newPullParser();parser.setInput(in,"UTF-8");
                for(int t=parser.getEventType();t!=XmlPullParser.END_DOCUMENT;t=parser.next()){
                    if(t==XmlPullParser.START_TAG&&"item".equals(parser.getName())){
                        String id=parser.getAttributeValue(null,"drawable"),component=parser.getAttributeValue(null,"component");
                        if(included.contains(id)&&component!=null){serializer.startTag(null,"item");serializer.attribute(null,"component",component);serializer.attribute(null,"drawable",id);serializer.endTag(null,"item");mapped++;}
                    }
                }
            }
            serializer.endTag(null,"resources");serializer.endDocument();serializer.flush();
            JSONObject manifest=new JSONObject();manifest.put("schema",1);manifest.put("era",selectedEra);manifest.put("pack_version","2.0.2");manifest.put("profile",j.profile.id);manifest.put("profile_label",j.profile.label);
            manifest.put("format",j.png?"PNG":"original_lossless");manifest.put("icons",included.size());manifest.put("shared_icons",shared);manifest.put("excluded_icons",source.length()-included.size());manifest.put("mapped_packages",filtered.length());manifest.put("component_entries",mapped);
            manifest.put("note","Archive of pack artwork and static mappings, not an APK or installed-app backup.");
            entries.add(BackupArchive.text("manifest.json",manifest.toString(2)));
            entries.add(BackupArchive.text("catalog.json",catalog.toString(2)));
            entries.add(BackupArchive.text("packages.json",filtered.toString(2)));
            entries.add(BackupArchive.text("appfilter.xml",xml.toString()));
            entries.add(BackupArchive.text("ASSET_CREDITS.md",readAsset(c,"ASSET_CREDITS.md")));
            entries.add(BackupArchive.text("README.txt","Nexus Retro 2.0 Alpha — Backup ("+j.profile.label+")\n\n"+included.size()+" image files in icons/. "+shared+" shared, "+(source.length()-included.size())+" excluded from the full collection.\nThe images retain their original dimensions and transparency. Static mapping metadata references included images; generic artwork may retain aliases for multiple brands. This archive is not an installable icon pack or a backup of app data. Extract images for manual use or use the metadata for your own icon-pack project. Check artwork redistribution rights and ASSET_CREDITS.md.\n"));
            j.entriesTotal=entries.size();j.status="Writing and checking archive…";
            BackupArchive.create(j.temp,entries,j::check,(done,total)->{j.entriesDone=done;j.entriesTotal=total;if(done==total)j.status="Verifying ZIP integrity…";});
            synchronized(BackupExporter.class){j.check();j.fileBytes=j.temp.length();j.status="ZIP verified. Save it to your phone.";j.phase=Phase.READY;}
        }catch(Exception e){
            delete(j);j.status=j.cancelled?"Backup cancelled":"Could not prepare ZIP: "+safeMessage(e);
            j.phase=j.cancelled?Phase.CANCELLED:Phase.FAILED;
        }
    }
    private static void copy(Context c,Job j,Uri uri){
        try{
            if(j.restored){
                Set<String> names=new HashSet<>();int icons=0;
                try(java.util.zip.ZipFile z=new java.util.zip.ZipFile(j.temp)){
                    java.util.Enumeration<? extends java.util.zip.ZipEntry> all=z.entries();
                    while(all.hasMoreElements()){String name=all.nextElement().getName();if(name.startsWith("icons/"))icons++;names.add(name);}
                }
                if(icons!=j.included||names.size()!=j.included+6)throw new IOException("Recovered ZIP contents differ");
                BackupArchive.verify(j.temp,names,j::check);j.restored=false;
            }
            MessageDigest hash=MessageDigest.getInstance("SHA-256");byte[] b=new byte[65536];long count=0;
            OutputStream raw=c.getContentResolver().openOutputStream(uri,"w");
            if(raw==null)throw new IOException("Storage provider unavailable");
            try(OutputStream out=new BufferedOutputStream(raw,65536);InputStream in=new BufferedInputStream(new FileInputStream(j.temp),65536)){
                int n;while((n=in.read(b))!=-1){out.write(b,0,n);hash.update(b,0,n);count+=n;j.copyBytes=count;}
            }
            if(count!=j.fileBytes)throw new IOException("Saved size differs from prepared archive");
            byte[] expected=hash.digest();byte[] actual=null;
            j.status="Checking saved file…";
            try(InputStream in=c.getContentResolver().openInputStream(uri)){
                if(in!=null){MessageDigest check=MessageDigest.getInstance("SHA-256");int n;while((n=in.read(b))!=-1)check.update(b,0,n);actual=check.digest();}
            }catch(Exception ignored){/* Some document providers do not permit readback. */}
            if(actual!=null&&!MessageDigest.isEqual(expected,actual))throw new IOException("Saved file did not match prepared ZIP");
            j.readbackVerified=actual!=null;delete(j);j.status=j.readbackVerified?"ZIP saved and verified.":"ZIP saved. Storage provider did not permit readback; archive was verified before saving.";j.phase=Phase.DONE;
        }catch(Exception e){
            j.status="Save failed. Try another location; check for an incomplete file. "+safeMessage(e);
            j.phase=Phase.READY;
        }
    }
    private static String safeMessage(Exception e){String s=e.getMessage();if(s==null)return e.getClass().getSimpleName();return s.length()>140?s.substring(0,140):s;}
}
