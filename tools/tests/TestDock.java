package io.nexus.retroicons;
public class TestDock{
 public static void main(String[] args){
 int n=0;
 for(int screen:new int[]{280,320,360,393,412,600,1080})for(float scale:new float[]{.85f,1,1.3f,2})for(boolean center:new boolean[]{true,false}){
 int w=DockGeometry.width(screen,scale,center);
 if(w>screen-24||w<200) throw new AssertionError();
 for(boolean rtl:new boolean[]{true,false}){
 for(int i=0;i<4;i++){
 float x=(i+.5f)*w/4;
 if(Math.round(DockGeometry.position(x,w,rtl))!=(rtl?3-i:i))throw new AssertionError();
 }
 for(int i=-50;i<w+50;i++){
 float pos=DockGeometry.position(i,w,rtl);
 if(pos<0||pos>3||Math.abs(pos-DockGeometry.position(w-i,w,!rtl))>.0001f)throw new AssertionError();
 n++;
 }
 }
 }
 System.out.println("PASS: "+n+" dock positions incl. RTL, edges, text scaling");
 }
}
