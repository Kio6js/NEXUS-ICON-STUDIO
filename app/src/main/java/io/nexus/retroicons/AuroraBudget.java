package io.nexus.retroicons;

import android.app.*;
import android.content.Context;
import android.os.*;
import android.view.*;

/** Observe completed frames only. Never request an idle frame for profiling. */
final class AuroraBudget {
    private final Activity host;
    private Object monitor;
    private boolean reduced,low,active;
    private PrismDock dock;
    private float radius,bend,opacity;
    private int count,late,good;
    AuroraBudget(Activity activity){host=activity;}
    int bytes(){
        ActivityManager m=(ActivityManager)host.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();m.getMemoryInfo(info);
        low=m.isLowRamDevice()||info.lowMemory||info.availMem<512L*1024*1024;
        long cap=Runtime.getRuntime().maxMemory()/14;
        return (int)Math.max(2L<<20,Math.min(low?3L<<20:16L<<20,Math.min(cap,info.availMem/64)));
    }
    void bind(PrismDock d,float blur,float refraction,float tint){
        dock=d;radius=blur;bend=refraction;opacity=tint;apply();
    }
    void apply(){
        if(dock==null)return;
        float rate=host.getWindowManager().getDefaultDisplay().getRefreshRate();
        float k=low?.45f:reduced?.55f:1f;
        dock.interval=k<1?42:Math.max(8,Math.round(1000/Math.max(30,rate)));
        dock.tune(radius*k,bend*k,opacity);
    }
    void start(boolean saver){
        reduced=saver;active=true;if(dock!=null)dock.paused=false;count=late=good=0;apply();
        if(Build.VERSION.SDK_INT>=24&&!saver&&!low&&monitor==null)monitor=Api24.watch(this);
    }
    void stop(){
        active=false;
        if(Build.VERSION.SDK_INT>=24&&monitor!=null)Api24.remove(this,monitor);
        monitor=null;
        if(dock!=null)dock.pauseCapture();
    }
    void frame(long duration){
        if(!active||duration<=0)return;
        float hz=host.getWindowManager().getDefaultDisplay().getRefreshRate();
        if(duration>1.45e9/Math.max(30,hz))late++;
        if(++count<36)return;
        good=late<3?good+1:0;
        if(!reduced&&late>=8){reduced=true;apply();}
        else if(reduced&&good>=3){reduced=false;apply();}
        count=late=0;
    }
    private static class Api24{
        static Object watch(AuroraBudget b){
            Window.OnFrameMetricsAvailableListener l=(window,f,d)->b.frame(f.getMetric(FrameMetrics.TOTAL_DURATION));
            b.host.getWindow().addOnFrameMetricsAvailableListener(l,new Handler(Looper.getMainLooper()));return l;
        }
        static void remove(AuroraBudget b,Object l){b.host.getWindow().removeOnFrameMetricsAvailableListener((Window.OnFrameMetricsAvailableListener)l);}
    }
}
