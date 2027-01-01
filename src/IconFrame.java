package local.zeus.icons;

/** Pure pixel geometry for a detached icon during the last phase of a Home transition. */
final class IconFrame {
    private IconFrame() {}
    static boolean good(float v){return v>0f && !Float.isNaN(v) && !Float.isInfinite(v);}
    static float phase(float w,float h,float targetW,float targetH){
        if(!good(w)||!good(h)||!good(targetW)||!good(targetH))return 1f;
        float ratio=Math.max(w/targetW,h/targetH);
        float t=Math.max(0f,Math.min(1f,(ratio-1.30f)/0.55f));
        return t*t*(3f-2f*t);
    }
    static boolean fit(float l,float t,float r,float b,int iw,int ih,float[] out){
        float w=r-l,h=b-t;
        if(out==null||out.length<4||iw<1||ih<1||!good(w)||!good(h))return false;
        float s=Math.min(w/iw,h/ih), dw=iw*s,dh=ih*s;
        out[0]=l+(w-dw)*.5f;out[1]=t+(h-dh)*.5f;
        out[2]=out[0]+dw;out[3]=out[1]+dh;
        return true;
    }
}