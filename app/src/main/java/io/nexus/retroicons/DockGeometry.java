package io.nexus.retroicons;
final class DockGeometry {
    static float position(float x,int width,boolean rtl){
        float logical=(rtl?width-x:x)*4f/Math.max(1,width)-.5f;
        return Math.max(0f,Math.min(3f,logical));
    }
    static int width(int available,float scale,boolean centered){
        int target=Math.round(available*(centered?.81f:.74f));
        return Math.min(available-24,Math.min(420,Math.max(target,Math.round(272*Math.min(scale,1.45f)))));
    }
}
