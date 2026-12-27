package io.nexus.retroicons;

import android.animation.AnimatorSet;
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
    private AnimatorSet intro;
    private final ImageView mark;
    private final LinearLayout brand;
    private final TextView rights;
    private DotMatrix dots;
    final int backgroundColor;
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    StudioSplash(Context c,boolean minimal,AppearancePrefs prefs,UiStrings strings){
        super(c);
        boolean isVoid=prefs.theme==ThemeProfile.VOID;
        backgroundColor=isVoid?0xff000000:prefs.theme==ThemeProfile.AQUA?0xff103137:prefs.theme==ThemeProfile.SILK?0xff151820:BACKGROUND;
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
        TextView title=new TextView(c);title.setText(strings.get("Nexus Studio"));title.setTextColor(Color.WHITE);
        title.setTextSize(34);title.setGravity(Gravity.CENTER);title.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));title.setLetterSpacing(.035f);
        LinearLayout.LayoutParams titleLp=new LinearLayout.LayoutParams(-1,-2);titleLp.topMargin=dp(18);if(isVoid&&prefs.dotMatrix){dots=new DotMatrix(c,"NEXUS STUDIO",Color.WHITE);brand.addView(dots,new LinearLayout.LayoutParams(dp(240),dp(40)));if(!"en".equals(strings.language())){title.setTextSize(20);title.setLetterSpacing(0);brand.addView(title,titleLp);}}else brand.addView(title,titleLp);
        TextView author=new TextView(c);author.setText(strings.get("Made by Kiyarash"));author.setTextColor(isVoid?0xffd0d0d0:0xffc7d7e7);author.setTextSize(15);author.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams authorLp=new LinearLayout.LayoutParams(-1,-2);authorLp.topMargin=dp(9);brand.addView(author,authorLp);
        rights=new TextView(c);rights.setText(strings.get("Code: GPL-3.0-or-later"));rights.setTextColor(isVoid?0xffaaaaaa:0xff9aafc4);rights.setTextSize(12);rights.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rightsLp=new LinearLayout.LayoutParams(-1,-2);rightsLp.topMargin=dp(14);brand.addView(rights,rightsLp);
        setContentDescription(null);
    }
    void startMotion(){
        if(!Motion.enabled(getContext()))return;
        if(dots!=null)dots.reveal();
        mark.setRotation("swing".equals(Motion.mode())?-3f:0f);mark.setScaleX(.94f);mark.setScaleY(.94f);mark.setAlpha(.8f);
        AnimatorSet swing=new AnimatorSet();
        ObjectAnimator rotation=ObjectAnimator.ofFloat(mark,View.ROTATION,"swing".equals(Motion.mode())?-3f:0f,0f);
        rotation.setDuration(420);rotation.setInterpolator(new DecelerateInterpolator());
        ObjectAnimator sx=ObjectAnimator.ofFloat(mark,View.SCALE_X,.94f,1f);
        ObjectAnimator sy=ObjectAnimator.ofFloat(mark,View.SCALE_Y,.94f,1f);
        sx.setDuration(440);sy.setDuration(440);sx.setInterpolator(new DecelerateInterpolator());sy.setInterpolator(new DecelerateInterpolator());
        ObjectAnimator fade=ObjectAnimator.ofFloat(mark,View.ALPHA,.8f,1f);fade.setDuration(300);
        swing.playTogether(rotation,sx,sy,fade);intro=swing;intro.start();
    }
    void stopMotion(){if(intro!=null){intro.cancel();intro=null;}}
    @Override protected void onDetachedFromWindow(){stopMotion();super.onDetachedFromWindow();}
}
