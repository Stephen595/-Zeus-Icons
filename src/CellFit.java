package local.zeus.icons;
/** Only pixel-space maths. The launcher retains ownership of span, DB, measurement and hit routing. */
final class CellFit {
    static int pct(int n){return Math.max(50,Math.min(200,n));}
    static float clamp(float x,float a,float b){return Math.max(a,Math.min(b,x));}
    static final class Result {float scale,dx,dy,titleDy;}
    static Result fit(int percent,int w,int h,int x,int y,int cw,int ch,float pivotX,float pivotY,float titleY,float titleH,float gap){
        Result r=new Result();r.scale=1;
        if(percent==100||w<=0||h<=0||cw<=0||ch<=0)return r;
        float capY=h;
        // Never start from a geometry which already overlaps: leave unfamiliar native arrangements alone.
        boolean title=titleH>0&&titleY>=0&&titleY+titleH<=h+1;
        if(title){if(y+ch>titleY+1)return r;capY=h-titleH-gap;}
        float cap=Math.min((float)w/cw,capY/ch);
        if(cap<=0 || (percent>100&&cap<=1.0001f))return r;
        r.scale=Math.min(pct(percent)*0.01f,cap);
        float sw=cw*r.scale,sh=ch*r.scale;
        float l=x+pivotX*(1-r.scale),t=y+pivotY*(1-r.scale);
        float left=clamp(x+(cw-sw)/2f,0,w-sw),top=clamp(y+(ch-sh)/2f,0,capY-sh);
        r.dx=left-l;r.dy=top-t;
        if(title)r.titleDy=Math.max(0,top+sh+gap-titleY);
        return r;
    }
}