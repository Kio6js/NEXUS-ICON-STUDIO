package io.nexus.retroicons;

/** Original Nexus skin tokens. No duplicated layouts, custom engines, or OEM dependencies. */
enum ThemeProfile {
    MATERIAL("material","Material You","Dynamic color", "smooth"),
    STEEL("steel","Nexus Steel","Retro metal", "swing"),
    SILK("silk","Nexus Silk","Soft minimalism", "swing"),
    AQUA("aqua","Nexus Aqua","Fluid color", "flow"),
    VOID("void","Nexus Void","Industrial monochrome", "signal"),
    NEXUS("nexus","Nexus Signature","Deep glass", "flow");
    final String id,title,description,motion;
    ThemeProfile(String id,String title,String description,String motion){this.id=id;this.title=title;this.description=description;this.motion=motion;}
    static ThemeProfile from(String id,ThemeProfile fallback){if("candy".equals(id))return NEXUS;for(ThemeProfile t:values())if(t.id.equals(id))return t;return fallback;}
    static ThemeProfile migrate(String id,boolean classic){return from(id,classic?STEEL:MATERIAL);}
    int radius(int base){
        if(base<8)return base;
        switch(this){case SILK:return base>=24?22:14;case AQUA:return base>=22?30:24;case VOID:return base>=24?24:12;case NEXUS:return base>=24?32:20;default:return base;}
    }
    int titleSize(){return this==SILK?29:this==AQUA?27:this==VOID?25:24;}
    int gridGap(){return this==VOID?6:this==SILK?7:9;}
    // background, surface, foreground, secondary, primary, onPrimary, container, onContainer, outline, outlineVariant, dialog.
    int[] palette(boolean dark,boolean pure){
        switch(this){
            case NEXUS:return dark?new int[]{0xff201a2c,0xff2e253b,0xfffff4fd,0xffd5c6e0,0xfff5b5d7,0xff40203c,0xff4b3459,0xfffce7ff,0xffae9abf,0xff584765,0xff352943}:new int[]{0xfffff7ee,0xfffffdfb,0xff33233e,0xff65526a,0xff91417b,0xffffffff,0xfff9dced,0xff512d53,0xff9a7995,0xffe9cfdd,0xfffff3f8};
            case SILK:return dark?new int[]{0xff111214,0xff202226,0xfff1f3f5,0xffb3b9c3,0xffa6caff,0xff102b4b,0xff293a51,0xffd5e6ff,0xff858b96,0xff353941,0xff292c31}
                :new int[]{0xfff3f4f6,0xffffffff,0xff1a1d24,0xff515965,0xff245eae,0xffffffff,0xffe2edff,0xff19437b,0xff788292,0xffdfe3e9,0xffffffff};
            case AQUA:return dark?new int[]{0xff101f23,0xff1c3236,0xffeaf8f6,0xffb4d2d0,0xff87e2cc,0xff09392f,0xff294b4e,0xffcff8ef,0xff789d9b,0xff395559,0xff243e42}
                :new int[]{0xffeff7f6,0xfffcfffe,0xff142f35,0xff476267,0xff176c63,0xffffffff,0xffd6f1e9,0xff1c524a,0xff728e90,0xffc7dfdc,0xfffafffd};
            case VOID:return dark?new int[]{pure?0xff000000:0xff111111,0xff202020,0xfff4f4f4,0xffb8b8b8,0xffefefef,0xff101010,0xff303030,0xfff5f5f5,0xff888888,0xff373737,0xff1b1b1b}
                :new int[]{0xfff5f5f5,0xffffffff,0xff181818,0xff535353,0xff242424,0xffffffff,0xffe4e4e4,0xff181818,0xff777777,0xffd4d4d4,0xffffffff};
            default:throw new IllegalStateException("Legacy palette is contextual");
        }
    }
    boolean isNew(){return this==SILK||this==AQUA||this==VOID||this==NEXUS;}
}
