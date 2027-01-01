package local.zeus.icons;
final class PresentedMath {
    static float columnScale(float a,float b){return (float)Math.hypot(a,b);}
    static int pct(float value){return Float.isFinite(value)&&value>=0?Math.round(value*100f):-1;}
    // Only measure stable normal-axis transforms. Page transitions are not resize evidence.
    static boolean normalRoot(float sx,float sy,float kx,float ky){
        return Math.abs(sx-1)<.015f&&Math.abs(sy-1)<.015f&&Math.abs(kx)<.015f&&Math.abs(ky)<.015f;
    }
    static int shown(float presented,float natural,float rootScale){
        return natural>0&&rootScale>0?pct(presented/natural/rootScale):-1;
    }
}
