package local.zeus.icons;

/** Pure palette logic. These colors belong to Zeus settings, never to the launcher. */
final class ThemePalette {
    static final int SYSTEM=0, LIGHT=1, DARK=2;
    static final String[] MODES={"Системная","Светлая","Тёмная"};
    static final String[] ACCENTS={"Бирюза","Кобальт","Ирис","Янтарь"};
    private static final int[] DAY={0xff00665c,0xff195ab0,0xff654497,0xff885020};
    private static final int[] NIGHT={0xff78d9c6,0xffa4c7ff,0xffd0b4ff,0xffffbd86};
    final int mode,index,ink,muted,accent,secondary,background,surface,onAccent,tint,copper,blue,ripple;
    final boolean dark;
    ThemePalette(int savedMode,int savedAccent,boolean night){
        mode=savedMode>=0&&savedMode<=2?savedMode:SYSTEM;
        index=savedAccent>=0&&savedAccent<DAY.length?savedAccent:0;
        dark=mode==DARK||(mode==SYSTEM&&night);
        ink=dark?0xffeff5f8:0xff162832;
        muted=dark?0xffb4c1ca:0xff425660;
        background=dark?0xff11171c:0xfff0f4f4;
        surface=dark?0xff1c252c:0xffffffff;
        accent=accent(index,dark); secondary=accent((index+2)%DAY.length,dark);
        onAccent=dark?0xff101c22:0xffffffff;
        tint=blend(surface,accent,dark?0.12:0.09);
        copper=dark?0xffffba95:0xff91421c;
        blue=dark?0xff9ec6fc:0xff245896;
        ripple=dark?0x2dffffff:0x24000000;
    }
    static int accent(int i,boolean night){return (night?NIGHT:DAY)[i];}
    static int blend(int a,int b,double weight){
        int result=0xff000000;
        for(int shift=0;shift<=16;shift+=8){
            int x=(a>>>shift)&255,y=(b>>>shift)&255;
            result|=((int)Math.round(x+(y-x)*weight))<<shift;
        }
        return result;
    }
}
