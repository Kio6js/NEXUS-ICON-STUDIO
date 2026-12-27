package io.nexus.retroicons;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
/** Original animated Java-era coffee cup dedication, respects motion settings. */
final class JavaEraView extends View {
 private final Paint p=new Paint(3);private long start;
 JavaEraView(Context c){super(c);setContentDescription("Java Era coffee cup and Nexus identity");}
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();start=SystemClock.uptimeMillis();invalidate();}
 @Override protected void onDraw(Canvas c){
  float w=getWidth(),h=getHeight(),cx=w/2f,cy=h*.50f;float unit=Math.min(w/200f,h/175f);
  c.save();c.translate(cx,cy);c.scale(unit,unit);
  float seconds=(SystemClock.uptimeMillis()-start)/1000f;
  float progress=Motion.enabled(getContext())?Math.min(1f,seconds/1.1f):1f;
  p.setStyle(Paint.Style.FILL);p.setColor(0xff171e2b);c.drawRoundRect(-96,-80,96,80,21,21,p);
  for(int i=0;i<24;i++){double angle=i*2*Math.PI/24;float rr=65+6*(float)Math.sin(seconds*2+i);p.setColor((Math.round(128*progress)<<24)|((i%2==0?0xB4C7FF:0xF5C47F)));c.drawCircle((float)Math.cos(angle)*rr,(float)Math.sin(angle)*rr,1.3f,p);}
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(7);p.setColor(0xffb5c8dc);c.drawOval(33,-14,61,23,p);p.setStyle(Paint.Style.FILL);
  p.setShader(new LinearGradient(-36,-20,36,43,new int[]{0xfff8ecd5,0xffc7d7e5,0xff7c92ad},null,Shader.TileMode.CLAMP));c.drawRoundRect(-39,-28,39,41,20,20,p);p.setShader(null);
  p.setColor(0xff493123);c.drawOval(-37,-31,37,-12,p);
  p.setColor(0xffe2c29b);c.drawOval(-33,-27,33,-17,p);
  p.setColor(0xffa17b51);c.drawOval(-28,-26,28,-19,p);
  int[] colors={0xff77a8ff,0xfff2c774,0xff77d5b5,0xffbc9dea};
  for(int i=0;i<4;i++){p.setColor(colors[i]);float x=-15+(i%2)*16,y=-3+(i/2)*16;c.drawRoundRect(x,y,x+13,y+13,4,4,p);}
  p.setColor(0xff677c98);c.drawOval(-52,41,52,48,p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.2f);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0xffc4def5);
  for(int i=0;i<3;i++){float x=-20+i*20,shift=5*(float)Math.sin(seconds*2+i);Path steam=new Path();steam.moveTo(x,-35);steam.cubicTo(x-7+shift,-46,x+8-shift,-55,x+shift,-66);c.drawPath(steam,p);}
  p.setStyle(Paint.Style.FILL);p.setColor(0xfff3e7d2);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(10);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));c.drawText("JAVA ERA  •  1.0 — 1.99",0,67,p);c.restore();
  if(Motion.enabled(getContext())&&seconds<8f&&isAttachedToWindow())postInvalidateDelayed(33);
 }
}
