package io.nexus.retroicons;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

final class TestBackup {
    public static void main(String[] args)throws Exception{
        List<String> rows=Files.readAllLines(Paths.get(args[0]));
        Map<String,Integer> expected=new LinkedHashMap<>();
        expected.put("nothing",1009);expected.put("samsung",1013);expected.put("xiaomi",1023);expected.put("oneplus",1027);expected.put("oppo",1029);expected.put("realme",1029);expected.put("vivo",1017);
        for(String id:Arrays.asList("pixel","motorola","sony","huawei","honor","asus","hmd","lg","universal"))expected.put(id,1007);
        expected.put("all",1065);
        File resources=new File(args[1]);File temp=new File(args[2]);
        if(!BackupProfiles.detect("Nothing","CMF","A142").id.equals("nothing"))throw new AssertionError("Nothing/CMF detection");
        if(!BackupProfiles.detect("Xiaomi","POCO","F6").id.equals("xiaomi"))throw new AssertionError("Xiaomi detection");
        if(!BackupProfiles.detect("oppo","realme","RMX").id.equals("realme"))throw new AssertionError("Realme priority");
        if(!BackupProfiles.detect("mystery","unknown","1234").id.equals("universal"))throw new AssertionError("Fallback");
        for(BackupProfiles.Profile profile:BackupProfiles.profiles()){
            int n=0;List<BackupArchive.Entry> files=new ArrayList<>();
            for(String line:rows){
                String[] fields=line.split("\t",2);
                if(profile.includes(fields[0],fields[1])){
                    n++;File source=new File(resources,fields[0]+".webp");
                    if(!source.isFile())throw new AssertionError("Missing "+source);
                    files.add(new BackupArchive.Entry("icons/"+source.getName(),out->{try(InputStream in=new FileInputStream(source)){BackupArchive.transfer(in,out);}}));
                }
            }
            if(n!=expected.get(profile.id)+435)throw new AssertionError(profile.id+" expected "+(expected.get(profile.id)+435)+" got "+n);
            System.out.println(profile.id+" "+n);
            if(profile.id.equals("nothing")||profile.id.equals("xiaomi")){
                File archive=new File(temp,profile.id+".zip");
                BackupArchive.create(archive,files,()->{},(done,total)->{});
                try(ZipFile zip=new ZipFile(archive)){
                    if(zip.size()!=n)throw new AssertionError("Zip file count");
                    if(zip.getEntry("icons/ic_r192_oppo_calendar.webp")!=null)throw new AssertionError("OPPO artwork leaked");
                    if((zip.getEntry("icons/ic_r192_xiaomi_parts.webp")!=null)!=profile.id.equals("xiaomi"))throw new AssertionError("Xiaomi profile ownership");
                    if(zip.getEntry("icons/ic_r192_hitman_go.webp")==null)throw new AssertionError("Shared game art missing");
                    if(zip.getEntry("icons/ic_global_samsung_good_lock.webp")!=null)throw new AssertionError("Other-brand art leaked");
                    if(profile.id.equals("nothing")&&zip.getEntry("icons/ic_device_glyph.webp")==null)throw new AssertionError("Missing Glyph");
                    if(profile.id.equals("xiaomi")&&zip.getEntry("icons/ic_device_glyph.webp")!=null)throw new AssertionError("Nothing art leaked");
                }
                System.out.println("Verified raw image ZIP "+archive.length()+" bytes");
            }
        }
        File cancel=new File(temp,"cancel.zip");try{
            BackupArchive.create(cancel,Arrays.asList(BackupArchive.text("a.txt","test")),()->{throw new InterruptedIOException("test cancel");},(a,b)->{});
            throw new AssertionError("Cancellation ignored");
        }catch(InterruptedIOException expectedCancel){}finally{cancel.delete();}
        System.out.println("PASS: all profile counts, brand detection, ZIP CRC and cancellation");
    }
}
