package local.zeus.icons;

public final class ThemePaletteTest {
    static int checks;
    static void ok(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static double l(int c){
        double[] a=new double[3];for(int i=0;i<3;i++){double v=((c>>>(16-8*i))&255)/255.;a[i]=v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4);}
        return a[0]*.2126+a[1]*.7152+a[2]*.0722;
    }
    static double contrast(int a,int b){double la=l(a)+.05,lb=l(b)+.05;return Math.max(la,lb)/Math.min(la,lb);}
    public static void main(String[] args){
        for(int mode=0;mode<3;mode++)for(int i=0;i<4;i++)for(boolean night:new boolean[]{false,true}){
            ThemePalette p=new ThemePalette(mode,i,night);
            ok(p.dark==(mode==2||(mode==0&&night)),"mode");
            for(int surface:new int[]{p.surface,p.background,p.tint})for(int color:new int[]{p.ink,p.muted,p.accent,p.secondary,p.copper,p.blue})
                ok(contrast(color,surface)>=4.5,"contrast "+mode+" "+i+" "+Integer.toHexString(color)+" "+Integer.toHexString(surface)+" "+contrast(color,surface));
            ok(contrast(p.accent,p.onAccent)>=4.5,"CTA");
            for(int j=0;j<4;j++)ok(contrast(ThemePalette.accent(j,p.dark),p.surface)>=3,"swatch");
        }
        for(int v:new int[]{Integer.MIN_VALUE,-1,3,101,Integer.MAX_VALUE}){
            ThemePalette p=new ThemePalette(v,8,false);ok(p.mode==0&&p.index==0&&!p.dark,"corruption fallback");
        }
        System.out.println(checks+" theme contrast, choice and fallback assertions passed.");
    }
}
