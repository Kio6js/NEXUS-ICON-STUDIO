package io.nexus.retroicons;
import android.content.Context;
import android.os.Build;
import android.view.Window;
import android.view.WindowManager;

/** One immutable snapshot per settings change, shared by Compose and View surfaces. */
final class PrismStyle {
    final int blur,bend,opacity;
    final float tint,headerTint;
    final String mode;
    final boolean active;
    PrismStyle(String mode,int blur,int bend,int opacity){
        this.mode=mode;
        this.blur=Math.max(0,Math.min(24,blur));
        this.bend="liquid".equals(mode)?Math.max(0,Math.min(40,bend)):0;
        this.opacity=Math.max(0,Math.min(65,opacity));
        tint=.18f+this.opacity*.009f;
        headerTint=.53f+this.opacity*.006f;
        active="liquid".equals(mode)||"frost".equals(mode);
    }
    static PrismStyle read(Context c,String mode){
        return new PrismStyle(mode,StudioPrefs.number(c,"blur",8,24),StudioPrefs.number(c,"refraction",22,40),StudioPrefs.number(c,"opacity",35,65));
    }
    void applyWindow(Window w){
        if(w==null||Build.VERSION.SDK_INT<31||!active||blur==0)return;
        try{
            if(!w.getWindowManager().isCrossWindowBlurEnabled())return;
            WindowManager.LayoutParams lp=w.getAttributes();
            lp.flags|=WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            lp.setBlurBehindRadius(Math.round(blur*w.getContext().getResources().getDisplayMetrics().density));
            w.setAttributes(lp);
        }catch(RuntimeException ignored){ /* OEM may not expose window blur. */ }
    }
}
