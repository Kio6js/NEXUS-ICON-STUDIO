package io.nexus.retroicons;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
/** Native dotted progress track: redraws only when ProgressBar updates its level. */
final class SignalProgress extends Drawable {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final int track,active;
    SignalProgress(int track,int active){this.track=track;this.active=active;}
    @Override public void draw(Canvas c){Rect r=getBounds();if(r.isEmpty())return;float h=r.height();int n=Math.max(1,Math.min(48,(int)(r.width()/(h*1.35f))));float step=r.width()/(float)n,rad=Math.min(h*.34f,step*.36f);int filled=Math.min(n,(getLevel()*n+9999)/10000);
        for(int i=0;i<n;i++){p.setColor(i<filled?active:track);c.drawCircle(r.left+(i+.5f)*step,r.exactCenterY(),rad,p);}}
    @Override protected boolean onLevelChange(int level){invalidateSelf();return true;}
    @Override public void setAlpha(int a){p.setAlpha(a);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
