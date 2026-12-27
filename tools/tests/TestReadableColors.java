package io.nexus.retroicons;

public final class TestReadableColors {
    private static int checked;
    private static double minimum=100;
    private static final int[] ACCENTS={0,0xff5078d5,0xff3f986d,0xff8966ce,0xffc77538,0xffc65b84,0xff82878e};
    private static final int[][] DARK={{0xff553b22,0xffffd39b},{0xff542d43,0xffffbbd9},{0xff294837,0xffb9efc2},{0xff293f60,0xffb9dbff},{0xff44335c,0xffe4caff}};
    private static final int[][] LIGHT={{0xffffe0b7,0xff633800},{0xffffd6e5,0xff76274b},{0xffd8efcf,0xff29522f},{0xffd7e9ff,0xff244d78},{0xffe8ddff,0xff53367d}};
    private static void pair(int bg,int ink){
        double r=ReadableColors.ratio(bg,ink);checked++;minimum=Math.min(minimum,r);
        if(r<4.5)throw new AssertionError("Low contrast "+r+" background="+Integer.toHexString(bg)+" ink="+Integer.toHexString(ink));
    }
    private static void fill(int background,int foreground,int secondary){
        int main=ReadableColors.main(background,foreground), support=ReadableColors.supporting(background,secondary);
        pair(background,main);pair(background,support);
        double possible=Math.max(ReadableColors.ratio(background,0xff000000),ReadableColors.ratio(background,0xffffffff));
        if(possible>=7 && ReadableColors.ratio(background,main)<7)throw new AssertionError("7:1 goal missed.");
    }
    private static int[] legacy(boolean d){
        return d?new int[]{0xff131318,0xff202029,0xffe5e2e9,0xffc6c4cf,0xffb3c6ff,0xff142c58,0xff30466e,0xffdce6ff,0xff8f8f9b,0xff454650,0xff292932}
            :new int[]{0xfffaf8ff,0xffeeedf5,0xff1b1b22,0xff494953,0xff365d9f,0xffffffff,0xffdce6ff,0xff102d58,0xff777781,0xffc8c7d0,0xfff0eff5};
    }
    public static void main(String[] args){
        for(ThemeProfile theme:ThemeProfile.values())for(boolean dark:new boolean[]{false,true})for(boolean pure:new boolean[]{false,true})for(int accent:ACCENTS){
            int[] p=theme.isNew()?theme.palette(dark,pure):legacy(dark);
            int b=p[0],s=p[1],fg=p[2],muted=p[3],primary=p[4],onPrimary=p[5],container=p[6],onContainer=p[7];
            if(accent!=0){
                primary=ReadableColors.mix(accent,dark?0xffffffff:0xff000000,theme.isNew()?(dark?.42:.27):(dark?.40:.17));
                container=ReadableColors.mix(accent,dark?b:0xffffffff,theme.isNew()?(dark?.72:.78):(dark?.54:.76));
                onPrimary=dark?0xff101010:0xffffffff;
                onContainer=fg;
            }
            // All native Compose screen, card, menu, button and accent surfaces.
            for(int background:new int[]{b,s,p[10],container,ReadableColors.mix(s,container,.38),ReadableColors.mix(s,container,.18)}){
                fill(background,fg,muted);
                fill(background,0xff000000,0xff000000); // reproduces inherited black in screenshot
            }
            int btn=ReadableColors.control(b,primary);
            pair(b,btn);pair(btn,ReadableColors.control(btn,onPrimary));
            pair(container,ReadableColors.main(container,onContainer));
            for(int[] pop:dark?DARK:LIGHT){
                int card=ReadableColors.mix(s,pop[0],.22);
                fill(card,fg,muted);
                fill(ReadableColors.mix(container,pop[0],.30),onContainer,onContainer);
                pair(pop[0],ReadableColors.main(pop[0],pop[1]));
            }
        }
        // Arbitrary vendor palettes, not just the colors baked into the app.
        java.util.Random random=new java.util.Random(204);
        for(int i=0;i<10000;i++){
            int b=0xff000000|random.nextInt(0x1000000);
            int f=0xff000000|random.nextInt(0x1000000);
            fill(b,f,0xff000000);
        }
        System.out.printf(java.util.Locale.ROOT,"PASS: %,d rendered-role contrast checks; minimum %.3f:1, 7:1 where physically possible.%n",checked,minimum);
    }
}
