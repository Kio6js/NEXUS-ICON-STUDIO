package io.nexus.retroicons;

/** WCAG relative-luminance contrast. Independent of Android, testable on the host. */
final class ReadableColors {
    private ReadableColors(){}
    private static double channel(int value){
        double s=value/255.0;
        return s<=0.04045?s/12.92:Math.pow((s+0.055)/1.055,2.4);
    }
    static double luminance(int color){
        return .2126*channel((color>>>16)&255)+.7152*channel((color>>>8)&255)+.0722*channel(color&255);
    }
    static double ratio(int a,int b){
        double x=luminance(a),y=luminance(b);
        return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);
    }
    static int opaque(int c){return c|0xff000000;}
    static int mix(int a,int b,double amount){
        int r=(int)Math.round(((a>>>16)&255)*(1-amount)+((b>>>16)&255)*amount);
        int g=(int)Math.round(((a>>>8)&255)*(1-amount)+((b>>>8)&255)*amount);
        int l=(int)Math.round((a&255)*(1-amount)+(b&255)*amount);
        return 0xff000000|(r<<16)|(g<<8)|l;
    }
    static int ink(int background,int preferred,double minimum){
        background=opaque(background);preferred=opaque(preferred);
        if(ratio(background,preferred)>=minimum)return preferred;
        int target=ratio(background,0xffffffff)>=ratio(background,0xff000000)?0xffffffff:0xff000000;
        if(ratio(background,target)<minimum)return target;
        // Move only as far towards the high-contrast endpoint as necessary.
        double low=0,high=1;
        for(int i=0;i<18;i++){
            double mid=(low+high)*.5;
            if(ratio(background,mix(preferred,target,mid))>=minimum)high=mid;else low=mid;
        }
        int result=mix(preferred,target,high);
        return ratio(background,result)>=minimum?result:target;
    }
    static int main(int background,int preferred){return ink(background,preferred,7.0);}
    static int supporting(int background,int preferred){return ink(background,preferred,4.5);}
    static int control(int background,int preferred){return ink(background,preferred,4.5);}
}
