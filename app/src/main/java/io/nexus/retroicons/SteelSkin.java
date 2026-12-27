package io.nexus.retroicons;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import java.util.Random;

/** Original Nexus Steel surfaces: small reusable tile, native gradients and bevels. */
final class SteelSkin {
    private final boolean dark;
    private final float density;
    private final int tint;
    private static Bitmap lightTile, darkTile, brushedTile;
    SteelSkin(Context context, boolean dark) {this(context,dark,0);}
    SteelSkin(Context context, boolean dark,int tint) {
        this.tint=tint;this.dark=dark; density=context.getResources().getDisplayMetrics().density;
    }
    int dp(float n){return Math.round(n*density);}
    int fg(){return dark?0xffe8edf0:0xff19242e;}
    int muted(){return dark?0xffb5c0c9:0xff465564;}
    int surface(){return dark?0xff303944:0xfff1f3f4;}
    int background(){return dark?0xff2b3037:0xffd7dde1;}
    int barColor(){return 0xff233d51;}
    int navigationColor(){return 0xff20272e;}
    static synchronized Bitmap tile(boolean dark) {
        Bitmap t=dark?darkTile:lightTile; if(t!=null)return t;
        int n=64; int[] px=new int[n*n]; Random random=new Random(201206);
        int[] base=dark?new int[]{45,50,57}:new int[]{215,221,225};
        for(int y=0;y<n;y++) for(int x=0;x<n;x++){
            int noise=random.nextInt(7)-3;
            int weave=(x%4==0?3:0)+(y%4==0?2:0)-((x%4==2||y%4==2)?2:0)+noise;
            px[y*n+x]=Color.rgb(base[0]+weave,base[1]+weave,base[2]+weave);
        }
        t=Bitmap.createBitmap(px,n,n,Bitmap.Config.ARGB_8888);
        if(dark)darkTile=t;else lightTile=t;return t;
    }
    static synchronized Bitmap brushedTile(){
        if(brushedTile!=null)return brushedTile;
        int w=64,h=16;int[] px=new int[w*h];Random rnd=new Random(2014);
        for(int y=0;y<h;y++){int strip=rnd.nextInt(9)-4;for(int x=0;x<w;x++){
            int a=strip+rnd.nextInt(5)-2;px[y*w+x]=Color.argb(Math.abs(a)*2,a>=0?255:0,a>=0?255:0,a>=0?255:0);
        }}
        brushedTile=Bitmap.createBitmap(px,w,h,Bitmap.Config.ARGB_8888);return brushedTile;
    }
    Drawable fabric(){
        return new Drawable(){
            final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
            final BitmapShader shader=new BitmapShader(tile(dark),Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
            {Matrix m=new Matrix();float scale=Math.max(1f,density*.8f);m.setScale(scale,scale);shader.setLocalMatrix(m);paint.setShader(shader);}
            public void draw(Canvas c){c.drawRect(getBounds(),paint);}
            public void setAlpha(int a){paint.setAlpha(a);invalidateSelf();}
            public void setColorFilter(ColorFilter f){paint.setColorFilter(f);invalidateSelf();}
            public int getOpacity(){return PixelFormat.OPAQUE;}
        };
    }
    private Drawable metal(int[] colors,int stroke,int radius, boolean inset) {
        return new Bevel(colors,stroke,dp(radius),Math.max(1,dp(1)),inset,false);
    }
    private Drawable brushed(int[] colors,int stroke,int radius){return new Bevel(colors,stroke,dp(radius),Math.max(1,dp(1)),false,true);}
    int[] highlighted(int[] fallback){return tint==0?fallback:new int[]{MaterialSkin.mix(tint,Color.WHITE,.23f),MaterialSkin.mix(tint,Color.BLACK,.20f),MaterialSkin.mix(tint,Color.BLACK,.45f)};}
    Drawable toolbar(){return brushed(highlighted(new int[]{0xff6287a0,0xff355b78,0xff203d56}),0xff192a38,0);}
    Drawable navBar(){return brushed(new int[]{0xff454e57,0xff303942,0xff20272e},0xff161c22,0);}
    Drawable panel(){return brushed(dark?new int[]{0xff49525c,0xff333b45,0xff272e36}:new int[]{0xfff7f8f9,0xffe2e6e9,0xffcbd2d8},dark?0xff181d22:0xff9ba8b1,8);}
    Drawable inset(){return metal(dark?new int[]{0xff20272f,0xff303943,0xff39424b}:new int[]{0xffb9c3ca,0xffeef1f3,0xfff9fafb},dark?0xff151a20:0xff8997a4,8,true);}
    Drawable summary(){return brushed(new int[]{0xff555f69,0xff333d47,0xff252d35},0xff1b232b,9);}
    Drawable dialog(){return brushed(dark?new int[]{0xff46515a,0xff343d46,0xff29323a}:new int[]{0xffeef1f3,0xffdce2e6,0xffcbd4db},dark?0xff171e24:0xff7f8f9b,11);}
    Drawable button(boolean primary){
        int[] up=primary?highlighted(new int[]{0xff5a87aa,0xff35668d,0xff244961}):dark?new int[]{0xff59636f,0xff414a54,0xff303840}:new int[]{0xfff7f8fa,0xffdce2e7,0xffbfcbd4};
        int[] down=primary?new int[]{0xff254d6c,0xff3c6b92,0xff77a2c1}:dark?new int[]{0xff252c33,0xff3a454f,0xff4b5865}:new int[]{0xffaabac4,0xffd1dbe2,0xffedf1f4};
        int border=primary?0xff203e56:dark?0xff151b21:0xff8395a3;
        StateListDrawable s=new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},metal(down,border,7,true));
        s.addState(new int[]{android.R.attr.state_focused},metal(up,0xff518ace,7,false));
        s.addState(new int[]{},metal(up,border,7,false));return s;
    }
    Drawable tab(boolean selected){
        StateListDrawable s=new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},metal(new int[]{0xff233f55,0xff315c7c,0xff517a96},0xff619bc3,7,true));
        s.addState(new int[]{android.R.attr.state_focused},metal(new int[]{0xff47637b,0xff314f67},0xff8ac5f2,7,false));
        s.addState(new int[]{},selected?metal(highlighted(new int[]{0xff5789aa,0xff345a79,0xff23415b}),0xff6bafd9,7,false):metal(new int[]{0xff424b55,0xff303942,0xff282f36},0xff20262d,4,false));
        return s;
    }
    Drawable row(boolean first, boolean last){
        int[] base=dark?new int[]{0xff414a54,0xff333c45}:new int[]{0xfff5f7f8,0xffe2e7eb};
        int[] hot=dark?new int[]{0xff334b60,0xff294052}:new int[]{0xffbad6e8,0xffd0e3ef};
        int border=dark?0xff242d35:0xffaab7c0;
        StateListDrawable s=new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},metal(hot,border,first||last?5:0,true));
        s.addState(new int[]{android.R.attr.state_focused},metal(hot,0xff568ec1,first||last?5:0,false));
        s.addState(new int[]{},metal(base,border,first||last?5:0,false));return s;
    }
    private static final class Bevel extends Drawable {
        final int[] colors;final int stroke;final float rad,line;final boolean inset;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final RectF r=new RectF(),inner=new RectF();
        Shader fill, rim;final BitmapShader grain;int alpha=255;ColorFilter filter;
        Bevel(int[] colors,int stroke,float rad,float line,boolean inset,boolean textured){this.colors=colors;this.stroke=stroke;this.rad=rad;this.line=line;this.inset=inset;grain=textured?new BitmapShader(brushedTile(),Shader.TileMode.REPEAT,Shader.TileMode.REPEAT):null;}
        @Override protected void onBoundsChange(Rect b){
            r.set(b.left+line*.5f,b.top+line*.5f,b.right-line*.5f,b.bottom-line*.5f);
            inner.set(r); inner.inset(line,line);
            float end=Math.max(r.top+1,r.bottom);
            fill=new LinearGradient(0,r.top,0,end,colors,null,Shader.TileMode.CLAMP);
            rim=new LinearGradient(0,r.top,0,end,inset?new int[]{0x55000000,0x10ffffff,0xa0ffffff}:new int[]{0x99ffffff,0x10ffffff,0x55000000},null,Shader.TileMode.CLAMP);
        }
        @Override public void draw(Canvas c){
            if(r.width()<=0||r.height()<=0)return;
            p.setColorFilter(filter);p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setAlpha(alpha);p.setShader(fill);c.drawRoundRect(r,rad,rad,p);
            if(grain!=null){p.setShader(grain);c.drawRoundRect(r,rad,rad,p);}
            p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(line);p.setColor(stroke);p.setAlpha(alpha);c.drawRoundRect(r,rad,rad,p);
            if(inner.width()>0&&inner.height()>0){p.setColor(Color.WHITE);p.setAlpha(alpha);p.setShader(rim);c.drawRoundRect(inner,Math.max(0,rad-line),Math.max(0,rad-line),p);}
            p.setShader(null);
        }
        @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
        @Override public void setColorFilter(ColorFilter f){filter=f;invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    /** Small custom, resolution-independent Nexus glyphs; no external icon library. */
    static final class Glyph extends View {
        final String type;final int color;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final Path path=new Path();
        Glyph(Context c,String type,int color){super(c);this.type=type;this.color=color;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        private void line(Canvas c,float x1,float y1,float x2,float y2){c.drawLine(x1,y1,x2,y2,p);}
        private void drawGlyph(Canvas c,int col){
            p.setColor(col);p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.STROKE);
            switch(type){
                case "gallery":
                    p.setStyle(Paint.Style.FILL);
                    for(int y=0;y<2;y++)for(int x=0;x<2;x++)c.drawRoundRect(3+x*10,3+y*10,10+x*10,10+y*10,1.5f,1.5f,p);
                    break;
                case "installed":
                    path.reset();path.moveTo(3,14);path.lineTo(3,20);path.lineTo(21,20);path.lineTo(21,14);path.lineTo(17,14);c.drawPath(path,p);
                    line(c,12,2,12,14);line(c,7.5f,9.5f,12,14);line(c,12,14,16.5f,9.5f);break;
                case "settings":
                    p.setStyle(Paint.Style.FILL);
                    for(int i=0;i<8;i++){c.save();c.rotate(i*45,12,12);c.drawRoundRect(10.2f,2,13.8f,6.5f,1,1,p);c.restore();}
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4.1f);c.drawCircle(12,12,6.5f,p);break;
                case "search":
                    c.drawCircle(10,10,6.4f,p);line(c,15,15,21,21);break;
                case "layers":
                    for(int y=3;y<=9;y+=6){path.reset();path.moveTo(2,7+y);path.lineTo(12,2+y);path.lineTo(22,7+y);path.lineTo(12,12+y);path.close();c.drawPath(path,p);}break;
                case "appearance":
                    c.drawRoundRect(3,4,21,20,2,2,p);line(c,12,4,12,20);p.setStyle(Paint.Style.FILL);c.drawRect(5,6,11,18,p);break;
                case "info":
                    c.drawCircle(12,12,9,p);line(c,12,10,12,17);p.setStyle(Paint.Style.FILL);c.drawCircle(12,7,1.1f,p);break;
                default: c.drawCircle(12,12,8,p);
            }
        }
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float scale=Math.min(getWidth(),getHeight())/26f;canvas.save();canvas.translate((getWidth()-24*scale)/2,(getHeight()-24*scale)/2);canvas.scale(scale,scale);canvas.save();canvas.translate(0,1);drawGlyph(canvas,0x45000000);canvas.restore();drawGlyph(canvas,color);canvas.restore();}
    }
}
