package io.nexus.retroicons;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** One-time native painting; no timers, generated bitmaps, or OEM artwork. */
final class IdentityArt extends Drawable {
    final ThemeProfile theme;final int base,second,accent,stroke;final float radius;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path path=new Path();
    IdentityArt(ThemeProfile theme,int base,int second,int accent,int stroke,float radius){this.theme=theme;this.base=base;this.second=second;this.accent=accent;this.stroke=stroke;this.radius=radius;}
    @Override public void draw(Canvas canvas){
        Rect r=getBounds();if(r.isEmpty())return;
        RectF b=new RectF(r);p.setStyle(Paint.Style.FILL);p.setShader(null);p.setColor(base);
        canvas.save();path.reset();path.addRoundRect(b,radius,radius,Path.Direction.CW);canvas.clipPath(path);
        if(theme==ThemeProfile.AQUA){
            p.setShader(new LinearGradient(b.left,b.top,b.right,b.bottom,new int[]{base,second},null,Shader.TileMode.CLAMP));canvas.drawRect(b,p);p.setShader(null);
            // Abstract fluid ribbons, away from the readable brand/heading.
            path.reset();float w=b.width(),h=b.height();path.moveTo(b.right,b.top);path.cubicTo(b.right-w*.39f,b.top+h*.31f,b.right-w*.14f,b.bottom-h*.10f,b.right-w*.48f,b.bottom);path.lineTo(b.right,b.bottom);path.close();
            p.setColor(MaterialSkin.mix(second,accent,.13f));canvas.drawPath(path,p);
            path.reset();path.moveTo(b.right,b.top+h*.28f);path.cubicTo(b.right-w*.14f,b.top+h*.42f,b.right-w*.04f,b.bottom-h*.15f,b.right-w*.27f,b.bottom);path.lineTo(b.right,b.bottom);path.close();
            p.setColor(MaterialSkin.mix(second,accent,.22f));canvas.drawPath(path,p);
        }else canvas.drawRect(b,p);
        canvas.restore();
        if(stroke!=0){p.setColor(stroke);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1f);b.inset(.5f,.5f);canvas.drawRoundRect(b,radius,radius,p);p.setStyle(Paint.Style.FILL);}
    }
    @Override public void setAlpha(int alpha){p.setAlpha(alpha);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
