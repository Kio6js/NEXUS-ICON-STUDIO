package io.nexus.retroicons;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.*;

/** Brand opening screen, rendered as native views rather than a heavyweight animation asset. */
final class StudioSplash extends FrameLayout {
    static final int BACKGROUND=0xff101a26;
    private ValueAnimator intro;
    private final boolean minimal;
    private final Paint wash=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int light; private final int vintage;
    private float phase=1f;
    private float unit;
    private final ImageView mark;
    private final LinearLayout brand;
    private final TextView rights;
    private DotMatrix dots;
    final int backgroundColor;
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    StudioSplash(Context c,boolean minimal,AppearancePrefs prefs,UiStrings strings){
        super(c);
        this.minimal=minimal;
        unit=getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        boolean isVoid=prefs.theme==ThemeProfile.VOID;
        backgroundColor=isVoid?0xff000000:prefs.theme==ThemeProfile.AQUA?0xff103137:prefs.theme==ThemeProfile.SILK?0xff151820:BACKGROUND;
        String era=StudioPrefs.era(c);
        vintage=era.equals("era2007_")?1:era.equals("era2010_")?2:era.equals("era2012_")?3:era.equals("era2026_")?4:era.equals("eramono_")?5:era.equals("erahyper_")?6:0;
        light=vintage>0?new int[]{0,0xff65dfef,0xffffb16c,0xffb3bacf,0xffbd9bff,0xffeeeeee,0xffff836e}[vintage]:isVoid?0xffeeeeee:prefs.theme==ThemeProfile.AQUA?0xff60ffe2:0xff87cfff;
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Math.max(1f,unit*.85f));
        ring.setColor(light);
        GradientDrawable backdrop=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{backgroundColor,isVoid?backgroundColor:MaterialSkin.mix(backgroundColor,Color.WHITE,.06f),backgroundColor});
        setBackground(backdrop);
        brand=new LinearLayout(c);brand.setOrientation(LinearLayout.VERTICAL);
        brand.setGravity(Gravity.CENTER_HORIZONTAL);brand.setPadding(dp(18),0,dp(18),0);
        FrameLayout.LayoutParams center=new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER);
        addView(brand,center);
        mark=new ImageView(c);mark.setImageResource(AdaptiveBrandEngine.icon(c,AdaptiveBrandEngine.target(c,prefs)));mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mark.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        brand.addView(mark,new LinearLayout.LayoutParams(dp(minimal?64:96),dp(minimal?64:96)));
        TextView title=new TextView(c);title.setText(strings.get("Nexus Studio")+" · Borealis");title.setTextColor(Color.WHITE);
        title.setTextSize(29);title.setGravity(Gravity.CENTER);title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));title.setLetterSpacing(.035f);
        LinearLayout.LayoutParams titleLp=new LinearLayout.LayoutParams(-1,-2);titleLp.topMargin=dp(18);if(isVoid&&prefs.dotMatrix){dots=new DotMatrix(c,"NEXUS STUDIO",Color.WHITE);brand.addView(dots,new LinearLayout.LayoutParams(dp(240),dp(40)));if(!"en".equals(strings.language())){title.setTextSize(20);title.setLetterSpacing(0);brand.addView(title,titleLp);}}else brand.addView(title,titleLp);
        TextView author=new TextView(c);author.setText(strings.get("Made by Kiyarash"));author.setTextColor(isVoid?0xffd0d0d0:0xffc7d7e7);author.setTextSize(14);author.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams authorLp=new LinearLayout.LayoutParams(-1,-2);authorLp.topMargin=dp(9);if(!minimal)brand.addView(author,authorLp);
        rights=new TextView(c);rights.setText(strings.get("Code: GPL-3.0-or-later"));rights.setTextColor(isVoid?0xffaaaaaa:0xff9aafc4);rights.setTextSize(12);rights.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rightsLp=new LinearLayout.LayoutParams(-1,-2);rightsLp.topMargin=dp(14);if(!minimal)brand.addView(rights,rightsLp);
        setContentDescription(null);
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);
        wash.setShader(new RadialGradient(0,0,Math.max(1f,Math.min(w*.62f,h*.45f)),
            new int[]{light,light&0xffffff},null,Shader.TileMode.CLAMP));
    }
    private static float smooth(float x){
        x=Math.max(0,Math.min(1,x));
        return x*x*(3-2*x);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        if(minimal||mark.getWidth()==0)return;
        float x=brand.getLeft()+mark.getLeft()+mark.getWidth()*.5f;
        float y=brand.getTop()+mark.getTop()+mark.getHeight()*.5f;
        c.save();c.translate(x,y);
        wash.setAlpha((int)(26+40*(1-phase)));
        c.drawCircle(0,0,Math.min(getWidth()*.63f,getHeight()*.46f),wash);
        for(int i=0;i<2+vintage%3;i++){
            float u=(phase-i*.115f)/.77f;
            if(u<=0||u>=1)continue;
            float radius=unit*(34+105*(1-(1-u)*(1-u)));
            ring.setAlpha((int)(132*smooth(u*6)*(1-smooth(u))));
            if(vintage==2||vintage==3||vintage==6)c.drawRoundRect(-radius,-radius,radius,radius,radius*.42f,radius*.42f,ring);else c.drawCircle(0,0,radius,ring);
            for(int j=0;j<6+vintage;j++){
                double angle=j*2*Math.PI/(6+vintage)+i*.63+u*.36;
                float px=radius*(float)Math.cos(angle),py=radius*(float)Math.sin(angle);
                c.drawCircle(px,py,unit*(2.5f-1.6f*u),ring);
            }
        }
        c.restore();
    }
    private void frame(float t){
        phase=t;
        float u=Math.min(1f,t*1.52f),e=1-(1-u)*(1-u)*(1-u);
        float scale=.72f+.28f*e+(minimal?0f:.055f*(float)Math.sin(Math.PI*u));
        mark.setAlpha(.24f+.76f*e);
        mark.setScaleX(scale);mark.setScaleY(scale);
        mark.setTranslationY(unit*10*(1-e));
        for(int i=1;i<brand.getChildCount();i++){
            View child=brand.getChildAt(i);
            float a=smooth((t-.085f*i)*2.15f);
            child.setAlpha(a);child.setTranslationY(unit*12*(1-a));
        }
        if(!minimal)invalidate();
    }
    void startMotion(){
        if(!Motion.enabled(getContext()))return;
        if(dots!=null)dots.reveal();
        stopMotion();frame(0);
        intro=ValueAnimator.ofFloat(0,1);
        intro.setInterpolator(new android.view.animation.LinearInterpolator());
        intro.setDuration(minimal?285:680);
        intro.addUpdateListener(a->frame(a.getAnimatedFraction()));
        intro.start();
    }
    void stopMotion(){if(intro!=null){intro.cancel();intro.removeAllUpdateListeners();intro=null;}}
    @Override protected void onDetachedFromWindow(){stopMotion();super.onDetachedFromWindow();}
}
