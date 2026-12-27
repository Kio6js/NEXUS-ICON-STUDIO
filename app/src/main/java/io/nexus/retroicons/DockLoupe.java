package io.nexus.retroicons;

import android.content.Context;
import android.graphics.*;
import android.text.TextPaint;
import android.text.TextUtils;

/** Refracts the entire four-slot strip, including fractional parts of adjacent labels. */
final class DockLoupe {
    static final int COLS=72, ROWS=16;
    final float[] vertices=new float[2*(COLS+1)*(ROWS+1)];
    final Bitmap strip;
    final Paint image=new Paint(3), edge=new Paint(3),wash=new Paint(3);
    final Path outline=new Path();
    final float w,h;
    DockLoupe(Context context,float width,float height,float slot,float step,float px,float font,
              String[] names,String[] glyphs,boolean rtl,int color,boolean night){
        w=width;h=height;
        strip=Bitmap.createBitmap(Math.max(1,Math.round(w)),Math.max(1,Math.round(h)),Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(strip);
        TextPaint text=new TextPaint(3);
        text.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        text.setTextSize(10*px*Math.min(font,1.55f));
        text.setColor(color);text.setTextAlign(Paint.Align.CENTER);
        int icon=Math.round((font>1.3f?22:28)*px);
        float top=(h-icon-12*px*Math.min(font,1.55f))/2;
        for(int i=0;i<4;i++){
            float x=slot/2+i*step;if(rtl)x=w-x;
            MaterialSkin.Glyph g=new MaterialSkin.Glyph(context,glyphs[i],color);
            g.layout(0,0,icon,icon);c.save();c.translate(x-icon*.5f,top);g.draw(c);c.restore();
            String label=TextUtils.ellipsize(names[i],text,Math.max(1,step-px*4),TextUtils.TruncateAt.END).toString();
            c.drawText(label,x,top+icon+text.getTextSize(),text);
        }
        edge.setStyle(Paint.Style.STROKE);edge.setStrokeWidth(1.25f*px);
        edge.setShader(new LinearGradient(0,0,0,h,new int[]{0xc0ffffff,0x33ffffff,0x44bdefff,0xfaffffff},null,Shader.TileMode.CLAMP));
        wash.setShader(new LinearGradient(0,0,0,h,new int[]{night?0x48ffffff:0x24000000,0x06ffffff,0x45ffffff},null,Shader.TileMode.CLAMP));
    }
    void prepare(float x,float rx,float ry,float lift){
        float y=h*.5f;
        outline.rewind();outline.addRoundRect(x-rx,y-ry,x+rx,y+ry,ry,ry,Path.Direction.CW);
        int k=0;
        for(int j=0;j<=ROWS;j++){
            float py=j*h/ROWS,dy=py-y;
            for(int i=0;i<=COLS;i++){
                float sx=i*w/COLS,dx=sx-x;
                float r=dx*dx/(rx*rx)+dy*dy/(ry*ry);
                float t=Math.max(0,1-r*.78f);
                float zoom=lift*t*(.26f+.17f*(1-t));
                vertices[k++]=sx+dx*zoom;
                vertices[k++]=py+dy*zoom*.89f;
            }
        }
    }
    void draw(Canvas c){
        c.save();c.clipPath(outline);c.drawPath(outline,wash);
        c.drawBitmapMesh(strip,COLS,ROWS,vertices,0,null,0,image);
        c.restore();c.drawPath(outline,edge);
    }
}
