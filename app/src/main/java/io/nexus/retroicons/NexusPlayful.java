package io.nexus.retroicons;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
/** An original warm, expressive visual system. Static decoration, no continuous draw loop. */
final class NexusPlayful {
    private static final int[][] LIGHT={{0xffffe0b7,0xff633800},{0xffffd6e5,0xff76274b},{0xffd8efcf,0xff29522f},{0xffd7e9ff,0xff244d78},{0xffe8ddff,0xff53367d}};
    private static final int[][] DARK={{0xff553b22,0xffffd39b},{0xff542d43,0xffffbbd9},{0xff294837,0xffb9efc2},{0xff293f60,0xffb9dbff},{0xff44335c,0xffe4caff}};
    static int[] colors(String key,boolean dark){int index=(key.hashCode()&0x7fffffff)%LIGHT.length;return (dark?DARK:LIGHT)[index];}
    static int heroInk(boolean dark){return dark?0xfffff4f4:0xff422b4b;}
    static Drawable hero(Context ctx,boolean dark){
        final float density=ctx.getResources().getDisplayMetrics().density;
        return new Drawable(){
            final Paint p=new Paint(3); final Path clip=new Path(); final RectF rect=new RectF();
            @Override public void draw(Canvas c){
                Rect b=getBounds();float w=b.width(),h=b.height();if(w<=0||h<=0)return;
                c.save();c.translate(b.left,b.top);rect.set(0,0,w,h);clip.reset();clip.addRoundRect(rect,30*density,30*density,Path.Direction.CW);c.clipPath(clip);
                p.setShader(new LinearGradient(0,0,w,h,dark?new int[]{0xff392a45,0xff453345,0xff313e53}:new int[]{0xffffe9cf,0xffffdce9,0xffe8e1ff},null,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);
                p.setColor(dark?0x205ed7ac:0x42a5ebc3);c.drawCircle(w*.94f,h*.05f,w*.28f,p);
                p.setColor(dark?0x2affc763:0x40ffb657);c.drawCircle(w*.90f,h*.88f,w*.22f,p);
                p.setColor(dark?0x26baa0ff:0x45bba5ff);c.drawCircle(w*.10f,h*.91f,w*.18f,p);
                c.restore();
            }
            @Override public void setAlpha(int a){p.setAlpha(a);}
            @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
            @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        };
    }
}
