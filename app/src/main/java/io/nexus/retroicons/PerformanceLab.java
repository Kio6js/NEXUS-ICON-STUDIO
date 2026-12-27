package io.nexus.retroicons;
import android.app.Activity;
import android.os.Build;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.FrameMetrics;
import android.view.Window;

/** Samples only actual rendered frames of Nexus while the lab is visible. */
final class PerformanceLab {
 private long windowStart,frames,totalNanos,slow;private final float hz;
 private final Window window;private Object listener;private boolean active;
 PerformanceLab(Activity a){window=a.getWindow();float hz=a.getWindowManager().getDefaultDisplay().getRefreshRate();this.hz=hz>0?hz:60f;}
 void start(Handler main){if(active)return;active=true;reset();if(Build.VERSION.SDK_INT>=24)listener=Api24.attach(window,this,main);}
 void stop(){active=false;if(Build.VERSION.SDK_INT>=24&&listener!=null)Api24.detach(window,listener);listener=null;}
 private void reset(){windowStart=SystemClock.elapsedRealtime();frames=slow=totalNanos=0;}
 void frame(long duration){if(!active||duration<=0)return;frames++;totalNanos+=duration;if(duration>1_000_000_000d/hz)slow++;}
 float refresh(){return hz;}
 Sample sample(){double seconds=Math.max(.001,(SystemClock.elapsedRealtime()-windowStart)/1000d);Sample s=new Sample(frames,frames/seconds,frames==0?0:totalNanos/1e6/frames,slow);reset();return s;}
 static final class Sample {final long frames,slow;final double fps,ms;Sample(long n,double rate,double t,long s){frames=n;fps=rate;ms=t;slow=s;}}
 static int thermal(android.content.Context c){if(Build.VERSION.SDK_INT>=29){PowerManager p=c.getSystemService(PowerManager.class);if(p!=null)return p.getCurrentThermalStatus();}return -1;}
 static class Api24{
  static Object attach(Window win,PerformanceLab lab,Handler main){Window.OnFrameMetricsAvailableListener l=(window,m,dropped)->lab.frame(m.getMetric(FrameMetrics.TOTAL_DURATION));win.addOnFrameMetricsAvailableListener(l,main);return l;}
  static void detach(Window w,Object l){w.removeOnFrameMetricsAvailableListener((Window.OnFrameMetricsAvailableListener)l);}
 }
}
