package local.zeus.icons;
/** Only positive isotropic, finite geometry. Nonstandard native transitions remain unchanged. */
final class FolderCloseMath{
    static boolean axis(float x,float y,float a,float b){
        return Float.isFinite(x)&&Float.isFinite(y)&&x>.2f&&y>.2f&&x<=3f&&y<=3f&&Math.abs(a)<.02f&&Math.abs(b)<.02f&&Math.abs(x-y)<.035f*Math.max(x,y);
    }
    static float factor(float w,float h,float targetW,float targetH){
        if(!(w>0&&h>0&&targetW>0&&targetH>0))return Float.NaN;
        float a=targetW/w,b=targetH/h;
        if(!Float.isFinite(a)||!Float.isFinite(b)||a<.45f||b<.45f||a>2.2f||b>2.2f||Math.abs(a-b)>.025f*Math.max(a,b))return Float.NaN;
        return (a+b)*.5f;
    }
    static boolean shift(float dx,float dy,float w,float h){
        return Float.isFinite(dx)&&Float.isFinite(dy)&&Math.abs(dx)<=Math.max(32,w)&&Math.abs(dy)<=Math.max(32,h);
    }
    static boolean matches(float l,float t,float r,float b,float L,float T,float R,float B){
        return Math.abs(l-L)<=2&&Math.abs(t-T)<=2&&Math.abs(r-R)<=2&&Math.abs(b-B)<=2;
    }
}