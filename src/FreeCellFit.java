package local.zeus.icons;
/** Draws an enlarged element inside desktop bounds, not necessarily its original cell. */
final class FreeCellFit {
    static CellFit.Result fit(int percent,int x,int y,int cw,int ch,float pivotX,float pivotY,float titleY,float titleH,float gap,
                              float left,float top,float right,float bottom){
        CellFit.Result r=new CellFit.Result();r.scale=1;
        if(percent==100||cw<=0||ch<=0||right<=left||bottom<=top)return r;
        boolean title=titleH>0&&titleY>=top&&titleY+titleH<=bottom+1;
        if(title&&y+ch>titleY+1)return r;
        float capY=bottom-(title?titleH+gap:0);
        float cap=Math.min((right-left)/cw,(capY-top)/ch);
        if(cap<=0 || (percent>100&&cap<=1.0001f))return r;
        r.scale=Math.min(CellFit.pct(percent)*0.01f,cap);
        float sw=cw*r.scale,sh=ch*r.scale;
        float l=x+pivotX*(1-r.scale),t=y+pivotY*(1-r.scale);
        float a=CellFit.clamp(x+(cw-sw)/2f,left,right-sw),b=CellFit.clamp(y+(ch-sh)/2f,top,capY-sh);
        r.dx=a-l;r.dy=b-t;r.titleDy=title?Math.max(0,b+sh+gap-titleY):0;
        return r;
    }
}
