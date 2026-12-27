package io.nexus.retroicons;
final class TestDeviceTheme{
 private static void expect(ThemeProfile expected,String m,String b,String model){ThemeProfile t=DeviceTheme.detect(m,b,model);if(t!=expected)throw new AssertionError(m+"/"+b+"/"+model+" -> "+t+" (expected "+expected+")");}
 public static void main(String[] args){
  expect(ThemeProfile.VOID,"Nothing","Nothing","A142");expect(ThemeProfile.VOID,"Nothing","CMF by Nothing","A059");expect(ThemeProfile.VOID,"unknown","","CMF Phone 2 Pro");
  expect(ThemeProfile.SILK,"Xiaomi","Redmi","2312DRA");expect(ThemeProfile.SILK,"Xiaomi","POCO","X6");expect(ThemeProfile.SILK,"unknown","","Redmi Note 13");
  expect(ThemeProfile.AQUA,"OPPO","OnePlus","CPH2609");expect(ThemeProfile.AQUA,"OnePlus","OnePlus","12");expect(ThemeProfile.AQUA,"realme","realme","RMX");expect(ThemeProfile.AQUA,"unknown","","OPPO Reno 12");
  expect(ThemeProfile.MATERIAL,"Google","google","Pixel 9");expect(ThemeProfile.MATERIAL,"samsung","samsung","SM-S938B");expect(ThemeProfile.MATERIAL,"Vivo","iQOO","V2405");expect(ThemeProfile.MATERIAL,"unknown","unknown","A142");expect(ThemeProfile.MATERIAL,null,null,null);
  expect(ThemeProfile.AQUA,"Xiaomi","OPPO","CPH");expect(ThemeProfile.MATERIAL,"unknown","notnothing","device");
  if(!DeviceTheme.defaultAuto(false,false,false)||DeviceTheme.defaultAuto(false,true,true)||DeviceTheme.defaultAuto(true,false,false)||!DeviceTheme.defaultAuto(true,true,true))throw new AssertionError("manual migration");
  System.out.println("PASS: 17 OEM/model cases + fresh/install upgrade/manual override policy.");
 }
}
