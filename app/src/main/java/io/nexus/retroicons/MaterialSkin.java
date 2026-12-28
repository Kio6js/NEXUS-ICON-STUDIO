package io.nexus.retroicons;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.View;

/** Native Material 3-inspired components using public system dynamic-color roles. */
final class MaterialSkin {
    final int background,surface,dialog,foreground,secondary,primary,onPrimary,container,onContainer,outline,outlineVariant;
    final boolean dark;
    final ThemeProfile profile;
    final int signal;
    final float density;
    MaterialSkin(Context context,boolean dark){this(context,dark,0);}
    MaterialSkin(Context context,boolean dark,int custom){
        this(context,dark,custom,ThemeProfile.MATERIAL,true,true);
    }
    MaterialSkin(Context context,boolean dark,int custom,ThemeProfile profile,boolean pure,boolean signalRed){
        this.dark=dark;this.profile=profile;density=context.getResources().getDisplayMetrics().density;
        if(profile.isNew()){
            int[] p=profile.palette(dark,pure);
            background=p[0];surface=p[1];foreground=p[2];secondary=p[3];
            primary=custom==0?p[4]:mix(custom,dark?Color.WHITE:Color.BLACK,dark?.42f:.27f);
            onPrimary=custom==0?p[5]:dark?0xff101010:Color.WHITE;
            container=custom==0?p[6]:mix(custom,dark?background:Color.WHITE,dark?.72f:.78f);
            onContainer=custom==0?p[7]:foreground;outline=p[8];outlineVariant=p[9];dialog=p[10];
            signal=profile==ThemeProfile.VOID&&signalRed?(dark?0xffff5360:0xffc92035):primary;
            return;
        }
        signal=0;
        int b=dark?0xff131318:0xfffaf8ff, s=dark?0xff202029:0xffeeedf5;
        int fg=dark?0xffe5e2e9:0xff1b1b22, muted=dark?0xffc6c4cf:0xff494953;
        int pr=dark?0xffb3c6ff:0xff365d9f,on=dark?0xff142c58:0xffffffff;
        int co=dark?0xff30466e:0xffdce6ff,oc=dark?0xffdce6ff:0xff102d58;
        int o=dark?0xff8f8f9b:0xff777781,ov=dark?0xff454650:0xffc8c7d0;
        if(Build.VERSION.SDK_INT>=31){
            b=context.getColor(dark?android.R.color.system_neutral1_900:android.R.color.system_neutral1_10);
            s=context.getColor(dark?android.R.color.system_neutral1_800:android.R.color.system_neutral1_50);
            fg=context.getColor(dark?android.R.color.system_neutral1_100:android.R.color.system_neutral1_900);
            muted=context.getColor(dark?android.R.color.system_neutral2_200:android.R.color.system_neutral2_700);
            pr=context.getColor(dark?android.R.color.system_accent1_200:android.R.color.system_accent1_600);
            on=context.getColor(dark?android.R.color.system_accent1_800:android.R.color.system_accent1_10);
            co=context.getColor(dark?android.R.color.system_accent1_700:android.R.color.system_accent1_100);
            oc=context.getColor(dark?android.R.color.system_accent1_100:android.R.color.system_accent1_900);
            o=context.getColor(dark?android.R.color.system_neutral2_400:android.R.color.system_neutral2_500);
            ov=context.getColor(dark?android.R.color.system_neutral2_700:android.R.color.system_neutral2_200);
        }
        // Semantic roles on newer Android; tonal fallbacks on Android 12–13.
        background=role(context,"system_surface",b,dark);
        surface=role(context,"system_surface_container",s,dark);
        foreground=role(context,"system_on_surface",fg,dark);
        secondary=role(context,"system_on_surface_variant",muted,dark);
        primary=custom==0?role(context,"system_primary",pr,dark):mix(custom,dark?Color.WHITE:Color.BLACK,dark?.40f:.17f);
        onPrimary=custom==0?role(context,"system_on_primary",on,dark):dark?mix(custom,Color.BLACK,.82f):Color.WHITE;
        container=custom==0?role(context,"system_primary_container",co,dark):mix(custom,dark?Color.BLACK:Color.WHITE,dark?.54f:.76f);
        onContainer=custom==0?role(context,"system_on_primary_container",oc,dark):mix(custom,dark?Color.WHITE:Color.BLACK,dark?.78f:.76f);
        outline=role(context,"system_outline",o,dark);
        outlineVariant=role(context,"system_outline_variant",ov,dark);
        // Material surface container high: a small neutral overlay for modal separation.
        dialog=mix(surface,foreground,dark?.055f:.025f);
    }
    private static int role(Context c,String name,int fallback,boolean dark){
        if(Build.VERSION.SDK_INT<34)return fallback;
        int id=c.getResources().getIdentifier(name+(dark?"_dark":"_light"),"color","android");
        try{return id==0?fallback:c.getColor(id);}catch(Exception e){return fallback;}
    }
    static int mix(int a,int b,float t){
        return Color.rgb(Math.round(Color.red(a)*(1-t)+Color.red(b)*t),Math.round(Color.green(a)*(1-t)+Color.green(b)*t),Math.round(Color.blue(a)*(1-t)+Color.blue(b)*t));
    }
    int dp(float n){return Math.round(n*density);}
    GradientDrawable shape(int color,int radius,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(profile.radius(radius)));
        if(stroke!=0)d.setStroke(Math.max(1,dp(1)),stroke);return d;
    }
    Drawable clickable(int fill,int radius,int stroke,int rippleColor){
        return new RippleDrawable(ColorStateList.valueOf((rippleColor&0x00ffffff)|0x24000000),shape(fill,radius,stroke),shape(Color.WHITE,radius,0));
    }
    Drawable filled(boolean enabled){
        if(enabled&&profile==ThemeProfile.AQUA){
            GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{primary,mix(primary,dark?Color.WHITE:Color.BLACK,.11f)});
            fill.setCornerRadius(dp(profile.radius(24)));
            return new RippleDrawable(ColorStateList.valueOf((onPrimary&0xffffff)|0x24000000),fill,shape(Color.WHITE,24,0));
        }
        return clickable(enabled?primary:mix(background,foreground,.12f),24,0,enabled?onPrimary:foreground);
    }
    Drawable tonal(){return clickable(container,24,0,onContainer);}
    Drawable filterChip(boolean active){return clickable(active?container:surface,15,active?0:outlineVariant,active?onContainer:foreground);}
    Drawable textButton(){return clickable(Color.TRANSPARENT,24,0,primary);}
    Drawable choice(boolean selected){return clickable(selected?container:surface,22,selected?primary:outlineVariant,selected?onContainer:foreground);}

    static final class Glyph extends View {
        final String icon;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final Path path=new Path();
        int color;boolean checked;
        Glyph(Context c,String icon,int color){super(c);this.icon=icon;this.color=color;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void update(int color,boolean checked){if(this.color==color&&this.checked==checked)return;this.color=color;this.checked=checked;invalidate();}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float scale=Math.min(getWidth(),getHeight())/24f;
            canvas.save();canvas.translate((getWidth()-24*scale)/2,(getHeight()-24*scale)/2);canvas.scale(scale,scale);
            p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);path.reset();
            if(("back".equals(icon)||"chevron".equals(icon))&&getLayoutDirection()==View.LAYOUT_DIRECTION_RTL){canvas.translate(24,0);canvas.scale(-1,1);}
            switch(icon){
                case "heart":path.moveTo(12,21);path.cubicTo(10,19,2,14,2,8);path.cubicTo(2,2,9,1,12,6);path.cubicTo(15,1,22,2,22,8);path.cubicTo(22,14,14,19,12,21);canvas.drawPath(path,p);break;
                case "clock":canvas.drawCircle(12,12,9,p);canvas.drawLine(12,6,12,12,p);canvas.drawLine(12,12,16,14,p);break;
                case "split":canvas.drawRoundRect(3,5,21,19,3,3,p);canvas.drawLine(12,2,12,22,p);break;
                case "back":path.moveTo(12,5);path.lineTo(5,12);path.lineTo(12,19);canvas.drawPath(path,p);canvas.drawLine(5,12,21,12,p);break;
                case "search":canvas.drawCircle(10.5f,10.5f,6.5f,p);canvas.drawLine(15.5f,15.5f,21,21,p);break;
                case "down":path.moveTo(6,9);path.lineTo(12,15);path.lineTo(18,9);canvas.drawPath(path,p);break;
                case "check":path.moveTo(5,12);path.lineTo(10,17);path.lineTo(19,7);canvas.drawPath(path,p);break;
                case "home":path.moveTo(3,10);path.lineTo(12,3);path.lineTo(21,10);path.lineTo(21,21);path.lineTo(14,21);path.lineTo(14,15);path.lineTo(10,15);path.lineTo(10,21);path.lineTo(3,21);path.close();canvas.drawPath(path,p);break;
                case "grid":for(int i=0;i<2;i++)for(int j=0;j<2;j++)canvas.drawRoundRect(3+i*10,3+j*10,11+i*10,11+j*10,2,2,p);break;
                case "filter":canvas.drawLine(4,7,20,7,p);canvas.drawLine(7,12,17,12,p);canvas.drawLine(10,17,14,17,p);break;
                case "close":canvas.drawLine(6,6,18,18,p);canvas.drawLine(18,6,6,18,p);break;
                case "settings":
                    for(int i=0;i<8;i++){canvas.save();canvas.rotate(i*45,12,12);canvas.drawLine(12,2,12,5,p);canvas.restore();}
                    canvas.drawCircle(12,12,7,p);canvas.drawCircle(12,12,3,p);break;
                case "chevron":path.moveTo(9,6);path.lineTo(15,12);path.lineTo(9,18);canvas.drawPath(path,p);break;
                case "radio":canvas.drawCircle(12,12,9,p);if(checked){p.setStyle(Paint.Style.FILL);canvas.drawCircle(12,12,5,p);}break;
                case "info":canvas.drawCircle(12,12,9,p);canvas.drawLine(12,10,12,17,p);p.setStyle(Paint.Style.FILL);canvas.drawCircle(12,7,1,p);break;
                case "layers":path.moveTo(2,8);path.lineTo(12,3);path.lineTo(22,8);path.lineTo(12,13);path.close();canvas.drawPath(path,p);path.reset();path.moveTo(2,12);path.lineTo(12,17);path.lineTo(22,12);canvas.drawPath(path,p);path.reset();path.moveTo(2,16);path.lineTo(12,21);path.lineTo(22,16);canvas.drawPath(path,p);break;
                case "sun":canvas.drawCircle(12,12,4.5f,p);for(int i=0;i<8;i++){canvas.save();canvas.rotate(i*45,12,12);canvas.drawLine(12,2,12,4,p);canvas.restore();}break;
                default:canvas.drawCircle(12,12,8,p);
            }
            canvas.restore();
        }
    }
    /** Tiny explanatory theme sample, not a screenshot; only native painted shapes. */
    static final class Preview extends View {
        final MaterialSkin m;final boolean classic;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Preview(Context context,MaterialSkin m,boolean classic){super(context);this.m=m;this.classic=classic;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        private void rect(Canvas c,float x,float y,float w,float h,float r,int color){p.setColor(color);p.setShader(null);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float sx=getWidth()/100f,sy=getHeight()/72f;c.save();c.scale(sx,sy);
            if(classic){
                rect(c,1,1,98,70,9,0xff657889);
                rect(c,4,4,92,64,6,0xffd6dde1);
                p.setShader(new LinearGradient(0,4,0,18,new int[]{0xff6689a3,0xff213e56},null,Shader.TileMode.CLAMP));c.drawRoundRect(4,4,96,18,5,5,p);p.setShader(null);
                rect(c,11,9,33,3,1,0xffe7eff4);
                rect(c,11,22,78,8,3,0xfff5f6f7);
                int[] colors={0xff3d82b4,0xff71a55a,0xffd18b34,0xff766fa6};
                for(int i=0;i<4;i++){int x=13+i*19;p.setShader(new LinearGradient(0,36,0,51,MaterialSkin.mix(colors[i],Color.WHITE,.38f),colors[i],Shader.TileMode.CLAMP));c.drawRoundRect(x,36,x+14,50,3,3,p);p.setShader(null);rect(c,x,52,14,2,1,0xff6a7580);}
                rect(c,4,59,92,9,3,0xff333a40);
            }else{
                rect(c,1,1,98,70,9,m.outlineVariant);rect(c,3,3,94,66,8,m.background);
                int[] iconColors={0xff5d8cbb,0xffd99b58,0xff739b75,0xffae85b0,0xff738895,0xffb76b6b};
                if(m.profile==ThemeProfile.SILK){
                    // Large title, grouped actions and one uninterrupted gallery surface.
                    rect(c,8,7,63,5,2,m.foreground);rect(c,8,14,30,2,1,m.secondary);
                    rect(c,8,20,84,11,5,m.surface);rect(c,10,22,40,7,3,m.container);rect(c,55,24,31,3,1,m.foreground);
                    rect(c,8,34,84,7,3,m.surface);rect(c,12,36,49,2,1,m.secondary);
                    rect(c,8,44,84,21,5,m.surface);
                    for(int i=0;i<4;i++){int x=13+i*20;rect(c,x,47,14,12,3,iconColors[i]);rect(c,x,61,14,1.8f,1,m.secondary);}
                }else if(m.profile==ThemeProfile.AQUA){
                    // Integrated fluid hero, pill control, spacious framed icons.
                    rect(c,8,7,84,27,9,m.surface);p.setColor(m.container);c.drawOval(56,7,92,34,p);
                    rect(c,13,12,40,4,2,m.foreground);rect(c,13,18,24,2,1,m.secondary);rect(c,13,23,36,8,4,m.primary);rect(c,53,23,34,8,4,m.container);
                    rect(c,8,37,84,7,4,m.surface);
                    for(int i=0;i<3;i++){int x=9+i*28;rect(c,x,47,26,18,6,m.surface);rect(c,x+6,49,14,12,4,iconColors[i]);rect(c,x+5,62,16,2,1,m.secondary);}
                }else if(m.profile==ThemeProfile.VOID){
                    for(int i=0;i<20;i++)for(int j=0;j<3;j++)if((i+j)%5!=0){p.setColor(m.foreground);c.drawCircle(9+i*2.35f,9+j*2.35f,.83f,p);}p.setColor(m.signal);c.drawCircle(88,10,2,p);
                    rect(c,8,16,84,1,0,m.outlineVariant);rect(c,8,20,84,10,3,m.outlineVariant);rect(c,9,21,41,8,2,m.primary);rect(c,51,21,40,8,2,m.background);
                    rect(c,8,33,84,8,2,m.outlineVariant);rect(c,9,34,82,6,2,m.background);
                    for(int i=0;i<4;i++){int x=8+i*21;rect(c,x,45,19,20,2,m.outlineVariant);rect(c,x+1,46,17,18,1,m.background);rect(c,x+4,48,11,11,2,iconColors[i]);rect(c,x+3,61,13,1.6f,1,m.secondary);}
                }else{
                    rect(c,10,9,40,5,2.5f,m.foreground);rect(c,10,19,80,10,5,m.container);rect(c,17,22,38,3,1.5f,m.onContainer);rect(c,10,35,37,23,7,m.surface);rect(c,53,35,37,23,7,m.surface);
                    rect(c,17,40,12,12,4,m.primary);rect(c,60,40,12,12,4,m.primary);rect(c,32,42,9,3,1.5f,m.secondary);rect(c,75,42,9,3,1.5f,m.secondary);
                }
            }
            c.restore();
        }
    }
}
