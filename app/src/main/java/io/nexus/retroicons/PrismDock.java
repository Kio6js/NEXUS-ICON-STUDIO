package io.nexus.retroicons;

import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.os.SystemClock;
import android.view.*;
import android.widget.FrameLayout;

/**
 * Prism 2: records the actual view-tree band beneath the glass into a hardware
 * RenderNode. A GPU RuntimeShader distorts that layer, never the navigation
 * controls. No screen recording, bitmap downsampling, or overlay permission.
 *
 * API 33+: liquid lens. API 31+: GPU frosted backdrop. Otherwise opaque.
 */
final class PrismDock extends FrameLayout {
    static class Header31 {
        static RenderEffect make(int w,int h,PrismStyle style,float density){
            if(w<2||h<2||!style.active)return null;
            if(Build.VERSION.SDK_INT>=33 && style.bend>0){
                try{return Lens33.effect(w,h,0,style.blur*density,style.bend*density,true);}
                catch(RuntimeException|LinkageError ignored){}
            }
            float b=style.blur*density;
            return b>0?RenderEffect.createBlurEffect(b,b,Shader.TileMode.CLAMP):null;
        }
    }
    final View source; final View backdrop;
    final String mode; final int tint,accent;
    float blur,refraction,opacity;
    int interval; boolean paused;
    void pauseCapture(){paused=true;removeCallbacks(refresh);queued=false;}
    private Object gpu;
    private long lastRecord;
    private boolean queued,thermalLimited,failed;
    private String renderer="Solid fallback";
    private final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG),rim=new Paint(Paint.ANTI_ALIAS_FLAG);
    private Shader cap;
    private final Path clip=new Path();
    private final RectF rect=new RectF();
    private final Runnable refresh=()->{queued=false;capture();};
    private final ViewTreeObserver.OnScrollChangedListener scroll=()->schedule();
    private final OnLayoutChangeListener resized=(v,l,t,r,b,ol,ot,or,ob)->schedule();

    PrismDock(Context c,View source,String mode,int tint,int accent,float blur,float refraction,float opacity,boolean animated){
        super(c);this.source=source;this.mode=mode;this.tint=tint;this.accent=accent;
        this.blur=Math.max(0,blur);this.refraction=Math.max(0,refraction);
        this.opacity=Math.max(.16f,Math.min(.92f,opacity));
        String perf=StudioPrefs.performance(c);
        this.interval="ultra".equals(perf)?17:33;
        setClipToPadding(false);setClipChildren(false);
        backdrop=new View(c){
            @Override protected void onDraw(Canvas canvas){drawGlass(canvas);}
        };backdrop.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(backdrop,new FrameLayout.LayoutParams(-1,-1));
        setElevation(4*getResources().getDisplayMetrics().density);
        setOutlineProvider(new ViewOutlineProvider(){
            public void getOutline(View v,android.graphics.Outline o){o.setRoundRect(0,0,v.getWidth(),v.getHeight(),v.getHeight()/2f);}
        });setClipToOutline(true);
    }

    /** Used by Compose scroll observers and native scroll containers. */
    void schedule(){
        if(paused||!isAttachedToWindow()||getWindowVisibility()!=View.VISIBLE||queued||"solid".equals(mode)||"off".equals(mode)||Build.VERSION.SDK_INT<31||failed)return;
        long delay=Math.max(0,interval-(SystemClock.uptimeMillis()-lastRecord));
        queued=true;postDelayed(refresh,delay);
    }
    void tune(float soft,float bend,float tintAmount){
        boolean changed=blur!=soft||refraction!=bend;
        blur=soft;refraction=bend;opacity=Math.max(.16f,Math.min(.92f,tintAmount));
        if(changed){release();failed=false;schedule();}
        backdrop.invalidate();
    }
    String renderer(){return "solid".equals(mode)?"Solid Dock":renderer;}
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        source.getViewTreeObserver().addOnScrollChangedListener(scroll);
        source.addOnLayoutChangeListener(resized);
        schedule();postDelayed(()->schedule(),120);
    }
    @Override protected void onDetachedFromWindow(){
        removeCallbacks(refresh);queued=false;
        if(source.getViewTreeObserver().isAlive())source.getViewTreeObserver().removeOnScrollChangedListener(scroll);
        source.removeOnLayoutChangeListener(resized);
        release();super.onDetachedFromWindow();
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);rim.setShader(null);cap=null;release();failed=false;schedule();}
    private void release(){if(Build.VERSION.SDK_INT>=31&&gpu!=null)Gpu31.release(gpu);gpu=null;}
    private void capture(){
        if(paused||!isAttachedToWindow()||getWindowVisibility()!=View.VISIBLE||getWidth()==0||getHeight()==0)return;
        lastRecord=SystemClock.uptimeMillis();
        if(Build.VERSION.SDK_INT<31||!source.isHardwareAccelerated()){renderer="Solid fallback";release();backdrop.invalidate();return;}
        thermalLimited=PerformanceLab.thermal(getContext())>=3;
        if(thermalLimited){renderer="Thermal fallback";release();backdrop.invalidate();return;}
        try{
            if(gpu==null)gpu=Gpu31.create(this);
            Gpu31.record(this,gpu);
            renderer=Gpu31.name(gpu);
        }catch(Exception|LinkageError failure){
            release();renderer="Solid fallback";failed=true;
        }
        backdrop.invalidate();
    }
    private void drawGlass(Canvas c){
        float w=getWidth(),h=getHeight(),r=h*.5f;
        if(w<=0||h<=0)return;
        rect.set(0,0,w,h);clip.reset();clip.addRoundRect(rect,r,r,Path.Direction.CW);
        c.save();c.clipPath(clip);
        boolean actual=false;
        if(gpu!=null&&Build.VERSION.SDK_INT>=31&&c.isHardwareAccelerated()&&!thermalLimited){
            try{actual=Gpu31.draw(c,gpu);}catch(Exception|LinkageError failure){actual=false;renderer="Solid fallback";failed=true;release();}
        }
        // Cover with a fully opaque color on unsupported hardware. No fake blur label.
        fill.setShader(null);fill.setColor((tint&0xffffff)|((int)(255*(actual?(.12f+.72f*opacity):1f))<<24));
        c.drawRoundRect(rect,r,r,fill);
        if(actual){
            // Reflective rim and specular cap. The lens itself is the RenderEffect above.
            fill.setColor(Color.WHITE);
            if(cap==null)cap=new LinearGradient(0,0,0,h,new int[]{0x38ffffff,0x04ffffff,0x00ffffff,0x19ffffff},new float[]{0f,.19f,.63f,1f},Shader.TileMode.CLAMP);fill.setShader(cap);
            c.drawRoundRect(rect,r,r,fill);fill.setShader(null);
        }
        c.restore();
        float px=Math.max(1,getResources().getDisplayMetrics().density);
        rim.setStyle(Paint.Style.STROKE);rim.setStrokeWidth(px);
        if(rim.getShader()==null)rim.setShader(new LinearGradient(0,0,w,h,new int[]{actual?0x66ffffff:0x42ffffff,0x16ffffff,0x44ffffff},new float[]{0,.55f,1},Shader.TileMode.CLAMP));
        c.drawRoundRect(px*.5f,px*.5f,w-px*.5f,h-px*.5f,r,r,rim);
    }
    private static class Gpu31 {
        final RenderNode node=new RenderNode("Nexus Prism 2");
        final int[] dock=new int[2],scene=new int[2];
        final int width,height,pad;final String kind;
        boolean recorded;
        Gpu31(PrismDock view){
            // Overscan gives the refraction and soft blur real pixels beyond the capsule.
            width=view.getWidth();height=view.getHeight();
            pad=Math.max(8,Math.min(96,(int)Math.ceil(view.refraction+view.blur*2+8)));
            node.setPosition(0,0,width+pad*2,height+pad*2);node.setClipToBounds(true);
            String candidate="GPU frost";
            if(Build.VERSION.SDK_INT>=33&&"liquid".equals(view.mode)){
                try{node.setRenderEffect(Lens33.effect(width,height,pad,view.blur,view.refraction));candidate="GPU liquid";}
                catch(Exception|LinkageError e){node.setRenderEffect(RenderEffect.createBlurEffect(Math.max(.1f,view.blur*.8f),Math.max(.1f,view.blur*.8f),Shader.TileMode.CLAMP));}
            }else node.setRenderEffect(RenderEffect.createBlurEffect(Math.max(.1f,view.blur*.8f),Math.max(.1f,view.blur*.8f),Shader.TileMode.CLAMP));
            kind=candidate;
        }
        static Object create(PrismDock v){return new Gpu31(v);}
        static void release(Object raw){Gpu31 g=(Gpu31)raw;g.node.discardDisplayList();g.recorded=false;}
        static String name(Object raw){return ((Gpu31)raw).kind;}
        static void record(PrismDock v,Object raw){
            Gpu31 g=(Gpu31)raw;int[] dock=g.dock,scene=g.scene;
            v.getLocationInWindow(dock);v.source.getLocationInWindow(scene);
            RecordingCanvas c=g.node.beginRecording(g.width+g.pad*2,g.height+g.pad*2);
            try{
                c.drawColor(v.tint);
                c.save();c.translate(scene[0]-dock[0]+g.pad,scene[1]-dock[1]+g.pad);
                // source is a sibling, never contains this glass or its controls.
                v.source.draw(c);c.restore();
            }finally{g.node.endRecording();}
            g.recorded=true;
        }
        static boolean draw(Canvas c,Object raw){
            Gpu31 g=(Gpu31)raw;if(!g.recorded||!g.node.hasDisplayList())return false;
            c.save();c.translate(-g.pad,-g.pad);c.drawRenderNode(g.node);c.restore();return true;
        }
    }
    static class Lens33 {
        static RenderEffect effect(float width,float height,float pad,float blur,float refraction){
            return effect(width,height,pad,blur,refraction,false);
        }
        static RenderEffect effect(float width,float height,float pad,float blur,float refraction,boolean panel){
            // Signed-distance capsule normal, refraction near the curved edges, weighted
            // 9-tap soft focus, subtle color dispersion. Input is live scene pixels.
            RuntimeShader shader=new RuntimeShader(
                "uniform shader scene; uniform float2 size; uniform float margin; uniform float bend; uniform float soft; uniform float panel;\n"+
                "half4 main(float2 p){\n"+
                " float2 q=p-float2(margin)-size*0.5;\n"+
                " float straight=max(0.0,(size.x-size.y)*0.5);\n"+
                " float2 v=float2(q.x-clamp(q.x,-straight,straight),q.y);\n"+
                " float dist=length(v); float2 n=v/max(dist,1.0);\n"+
                " float radius=max(1.0,size.y*0.5);\n"+
                " float edge=smoothstep(0.18,1.0,dist/radius);\n"+
                " if(panel>0.5){ float2 delta=size*0.5-abs(q); float band=min(32.0,size.y*0.32); float2 k=1.0-smoothstep(float2(0.0),float2(band),delta); edge=max(k.x,k.y); n=sign(q)*k; }\n"+
                " float2 s=p-n*min(bend,radius*0.52)*edge*edge;\n"+
                " float b=max(0.0,soft)*(0.35+0.65*edge);\n"+
                " half4 x=scene.eval(s)*0.24;\n"+
                " x+=(scene.eval(s+float2(b,0))+scene.eval(s-float2(b,0))+scene.eval(s+float2(0,b))+scene.eval(s-float2(0,b)))*0.12;\n"+
                " x+=(scene.eval(s+float2(b,b))+scene.eval(s+float2(-b,b))+scene.eval(s+float2(b,-b))+scene.eval(s-float2(b,b)))*0.07;\n"+
                " float chroma=edge*min(2.0,bend*0.065);\n"+
                " half4 red=scene.eval(s+n*chroma); half4 blue=scene.eval(s-n*chroma);\n"+
                " x.r=mix(x.r,red.r,half(edge*0.22)); x.b=mix(x.b,blue.b,half(edge*0.22));\n"+
                " half l=dot(x.rgb,half3(0.299,0.587,0.114));\n"+
                " x.rgb=clamp(mix(half3(l),x.rgb,half(1.14)),half3(0.0),half3(1.0)); return x;\n"+
                "}");
            shader.setFloatUniform("panel",panel?1f:0f);shader.setFloatUniform("size",width,height);shader.setFloatUniform("margin",pad);
            shader.setFloatUniform("bend",panel?refraction*.42f:Math.min(refraction,pad*.8f));shader.setFloatUniform("soft",panel?blur*.22f:Math.min(blur*.38f,pad*.20f));
            RenderEffect lens=RenderEffect.createRuntimeShaderEffect(shader,"scene");
            if(blur<.5f)return lens;
            float sigma=panel?blur*.68f:Math.min(pad*.29f,blur*.56f);
            return RenderEffect.createChainEffect(lens,RenderEffect.createBlurEffect(sigma,sigma,Shader.TileMode.CLAMP));
        }
    }
}
