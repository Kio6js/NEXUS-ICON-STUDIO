package io.nexus.retroicons;

import android.graphics.*;

final class AuroraArt {
    // Quantized hue buckets; use pixel averages for neutral or grayscale images too.
    static int palette(Bitmap image){
        long[][] bins=new long[13][4]; float[] hsv=new float[3];
        int w=image.getWidth(),h=image.getHeight();
        for(int y=0;y<h;y+=Math.max(1,h/48))for(int x=0;x<w;x+=Math.max(1,w/48)){
            int c=image.getPixel(x,y);if(Color.alpha(c)<100)continue;
            Color.colorToHSV(c,hsv);
            long[] b=bins[hsv[1]<.14f?12:Math.min(11,(int)(hsv[0]/30))];
            b[0]++;b[1]+=Color.red(c);b[2]+=Color.green(c);b[3]+=Color.blue(c);
        }
        long[] best=bins[12];
        for(long[] b:bins)if(b[0]>best[0])best=b;
        return best[0]==0?0xff648ad2:Color.rgb((int)(best[1]/best[0]),(int)(best[2]/best[0]),(int)(best[3]/best[0]));
    }
    static Bitmap mix(Bitmap input,int body,int depth,int color){
        int[] corner={55,84,38,100,92,42,90}, shine={98,23,52,38,18,0,45}, shade={34,49,82,15,20,7,30};
        String[] material={"glass","classic","metal","glass","glass","metal","metal"};
        Bitmap result=IconWorkshop.styled(input,corner[body],shine[body],84,shade[depth],material[body]);
        Canvas canvas=new Canvas(result);
        if(color!=0)canvas.drawColor((color&0xffffff)|0x66000000,PorterDuff.Mode.SRC_ATOP);
        if(body==5){
            ColorMatrix m=new ColorMatrix();m.setSaturation(0);
            Paint p=new Paint(3);p.setColorFilter(new ColorMatrixColorFilter(m));
            Bitmap mono=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
            new Canvas(mono).drawBitmap(result,0,0,p);return mono;
        }
        return result;
    }
}
