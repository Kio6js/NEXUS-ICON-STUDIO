package io.nexus.retroicons;

import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import android.view.animation.Interpolator;

/** Lightweight view-property animations; no layout remeasure or perpetual render loops. */
final class Motion {
    private static volatile String mode="swing";
    private static boolean haptic,playful;
    static void setPlayful(boolean value){playful=value;}
    private static final Interpolator SWING=new PathInterpolator(.20f,.75f,.25f,1f),SMOOTH=new PathInterpolator(.18f,.8f,.2f,1f),FLOW=new PathInterpolator(.22f,.75f,.15f,1f),PRESS=new DecelerateInterpolator();
    private Motion(){}
    static void configure(String value,boolean feedback){mode=value;haptic=feedback;}
    static String mode(){return mode;}
    static boolean enabled(Context c){return enabled(c,mode);}
    private static boolean enabled(Context c,String kind){if("off".equals(kind))return false;
        android.os.PowerManager pm=(android.os.PowerManager)c.getSystemService(Context.POWER_SERVICE);
        if(pm!=null&&pm.isPowerSaveMode())return false;
        if(Build.VERSION.SDK_INT>=26)return ValueAnimator.areAnimatorsEnabled();
        try{return Settings.Global.getFloat(c.getContentResolver(),Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0f;}catch(Exception e){return true;}}
    static long duration(){return duration(mode);}
    private static long duration(String kind){switch(kind){case "classic":return 240;case "smooth":return 310;case "flow":return 380;case "signal":return 260;default:return 300;}}
    private static Interpolator easing(String kind){return "swing".equals(kind)?SWING:"flow".equals(kind)?FLOW:SMOOTH;}
    static void enter(View v,float distance){enter(v,distance,mode);}
    static void enter(View v,float distance,String kind){
        v.animate().cancel();if(!enabled(v.getContext(),kind)){v.setAlpha(1);v.setTranslationY(0);v.setScaleX(1);v.setScaleY(1);return;}
        v.setAlpha(.90f);v.setTranslationY(Math.max(-12f,Math.min(12f,distance*.25f)));
        float start=1f;v.setScaleX(start);v.setScaleY(start);
        v.animate().alpha(1f).translationY(0).scaleX(1f).scaleY(1f).setInterpolator(easing(kind)).setDuration(duration(kind)).start();
    }
    static void tick(View v){if(haptic&&v!=null)v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}
    static void press(View v){
        v.setOnTouchListener((view,event)->{
            if(!view.isEnabled())return false;
            if(event.getActionMasked()==MotionEvent.ACTION_UP&&view.isPressed())tick(view);
            if(!enabled(view.getContext()))return false;
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    view.animate().cancel();view.animate().scaleX(playful?.98f:.985f).scaleY(playful?.98f:.985f).setInterpolator(PRESS).setDuration(95).start();break;
                case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
                    view.animate().cancel();view.animate().scaleX(1f).scaleY(1f).setInterpolator(easing(mode)).setDuration(175).start();break;
            }
            return false;
        });
    }
}
