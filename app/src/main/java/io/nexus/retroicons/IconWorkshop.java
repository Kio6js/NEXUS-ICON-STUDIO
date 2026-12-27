package io.nexus.retroicons;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.content.ContentResolver;
import android.net.Uri;
import java.io.*;
/** Render original user-selected artwork or launcher icon inside the existing retro silhouette. */
final class IconWorkshop {
 static Bitmap fromDrawable(Drawable d){Bitmap b=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);int w=Math.max(1,d.getIntrinsicWidth()),h=Math.max(1,d.getIntrinsicHeight());float scale=Math.min(248f/w,248f/h);int x=(256-(int)(w*scale))/2,y=(256-(int)(h*scale))/2;d.setBounds(x,y,256-x,256-y);d.draw(c);return b;}
 static Bitmap read(ContentResolver r,Uri uri)throws IOException{
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=r.openInputStream(uri)){BitmapFactory.decodeStream(in,null,o);}
  if(o.outWidth<=0||o.outHeight<=0||o.outWidth>20000||o.outHeight>20000)throw new IOException("Invalid image");
  o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>512)o.inSampleSize*=2;o.inJustDecodeBounds=false;
  try(InputStream in=r.openInputStream(uri)){Bitmap b=BitmapFactory.decodeStream(in,null,o);if(b==null)throw new IOException("Invalid image");return b;}
 }
 static Bitmap render(Bitmap input,int corner,int gloss,int tint){
  Bitmap out=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(out);Paint p=new Paint(3);float r=12+corner*.45f;RectF tile=new RectF(5,5,251,251);Path path=new Path();path.addRoundRect(tile,r,r,Path.Direction.CW);c.clipPath(path);
  int dark=MaterialSkin.mix(tint,Color.BLACK,.46f);p.setShader(new LinearGradient(0,0,0,256,new int[]{MaterialSkin.mix(tint,Color.WHITE,.23f),tint,dark},null,Shader.TileMode.CLAMP));c.drawRect(0,0,256,256,p);p.setShader(null);
  if(input!=null&&!input.isRecycled()){float scale=Math.min(206f/input.getWidth(),206f/input.getHeight());float w=input.getWidth()*scale,h=input.getHeight()*scale;RectF dst=new RectF((256-w)/2,(256-h)/2,(256+w)/2,(256+h)/2);c.drawBitmap(input,null,dst,p);}
  int alpha=Math.round(Math.max(0,Math.min(100,gloss))*1.15f);p.setShader(new LinearGradient(0,6,0,132,new int[]{(alpha<<24)|0xffffff,0x00ffffff},null,Shader.TileMode.CLAMP));c.drawRoundRect(6,6,250,134,r,r,p);p.setShader(null);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0x99ffffff);c.drawRoundRect(tile,r,r,p);return out;
 }
 static Bitmap styled(Bitmap input,int corner,int gloss,int size,int shade,String frame){
  Bitmap layer=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(layer);Paint p=new Paint(3);
  float pad=(256-size*2.42f)/2;
  RectF box=new RectF(pad,pad,256-pad,256-pad);
  p.setColor((shade*2)<<24);p.setMaskFilter(new BlurMaskFilter(9,BlurMaskFilter.Blur.NORMAL));
  c.drawRoundRect(pad,pad+7,256-pad,263-pad,35,35,p);
  p.setMaskFilter(null);p.setAlpha(255);c.drawBitmap(input,null,box,p);
  boolean metal=frame.equals("metal"),glass=frame.equals("glass");
  Bitmap out=render(layer,corner,gloss,metal?0xff667383:glass?0xff2079bd:0xff974929);
  Canvas surface=new Canvas(out);float r=12+corner*.45f;
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(metal?11:glass?4:6);
  p.setShader(new LinearGradient(0,0,210,256,metal?new int[]{0xff444750,Color.WHITE,0xff636979,Color.WHITE,0xff434650}:glass?new int[]{0xbbffffff,0x668cdeff,0xffdcdaff}:new int[]{0xff68401c,0xffefba6f,0xff653412},null,Shader.TileMode.CLAMP));
  surface.drawRoundRect(11,11,245,245,r,r,p);return out;
 }
}
