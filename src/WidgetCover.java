package local.zeus.icons;
/**
 * Widget anchor modes: preserve the centre of the native target.
 * In-cell enlargement is limited by symmetric space. Free enlargement uses
 * the requested scale and removes ONLY actual off-page overflow; the opposite
 * visible edge is not artificially cropped. Native grid and hit region remain.
 */
final class WidgetCover {
    static final class Result {
        CellFit.Result visual;int clipLeft,clipTop,clipRight,clipBottom;boolean cropped;
        Result(CellFit.Result v,int l,int t,int r,int b,boolean c){visual=v;clipLeft=l;clipTop=t;clipRight=r;clipBottom=b;cropped=c;}
    }
    private static CellFit.Result identity(){CellFit.Result r=new CellFit.Result();r.scale=1;return r;}

    private static final class Space {
        final float cx,cy,halfW,halfH,capY;
        final boolean title;
        Space(float x,float y,float hw,float hh,float cap,boolean tit){cx=x;cy=y;halfW=hw;halfH=hh;capY=cap;title=tit;}
    }

    private static Space space(int x,int y,int cw,int ch,float titleY,float titleH,float gap,
                               float left,float top,float right,float bottom){
        if(cw<=0||ch<=0||right<=left||bottom<=top)return null;
        boolean title=titleH>0;
        // Don't move the artwork/title in an unfamiliar native arrangement just to make room.
        if(title&&(titleY<top||titleY+titleH>bottom+1||y+ch>titleY+1))return null;
        float capY=bottom-(title?titleH+gap:0);
        float cx=x+cw*.5f,cy=y+ch*.5f;
        float hw=Math.min(cx-left,right-cx),hh=Math.min(cy-top,capY-cy);
        if(hw<=0||hh<=0)return null;
        return new Space(cx,cy,hw,hh,capY,title);
    }

    private static CellFit.Result centered(float factor,int cw,int ch,float pivotX,float pivotY,float titleY,float gap,
                                           Space s,float shownBottom){
        CellFit.Result r=new CellFit.Result();r.scale=factor;
        // Android transforms around the View pivot; compensate to use the native visual centre.
        r.dx=(cw*.5f-pivotX)*(1-factor);
        r.dy=(ch*.5f-pivotY)*(1-factor);
        r.titleDy=s.title?Math.max(0,shownBottom+gap-titleY):0;
        return r;
    }

    static CellFit.Result fitCentered(int pct,int x,int y,int cw,int ch,float pivotX,float pivotY,float titleY,float titleH,float gap,
                                      float left,float top,float right,float bottom){
        CellFit.Result r=identity();
        if(pct==100)return r;
        Space s=space(x,y,cw,ch,titleY,titleH,gap,left,top,right,bottom);
        if(s==null)return r;
        float cap=Math.min(2*s.halfW/cw,2*s.halfH/ch);
        if(cap<=0 || pct>100&&cap<=1.0001f)return r; // never shrink stock to fake enlargement
        float factor=Math.min(CellFit.pct(pct)*.01f,cap);
        return centered(factor,cw,ch,pivotX,pivotY,titleY,gap,s,s.cy+ch*factor*.5f);
    }

    static Result fit(int pct,int x,int y,int cw,int ch,float pivotX,float pivotY,float titleY,float titleH,float gap,
                      float left,float top,float right,float bottom){
        CellFit.Result normal=fitCentered(pct,x,y,cw,ch,pivotX,pivotY,titleY,titleH,gap,left,top,right,bottom);
        Result fallback=new Result(normal,0,0,Math.max(0,cw),Math.max(0,ch),false);
        if(pct<=100)return fallback;
        Space s=space(x,y,cw,ch,titleY,titleH,gap,left,top,right,bottom);
        if(s==null)return fallback;
        float factor=CellFit.pct(pct)*.01f;
        float contentLeft=s.cx-cw*factor*.5f,contentTop=s.cy-ch*factor*.5f;
        // Crop only actual overflow, independently on each edge. At the top edge the
        // bottom of the enlarged widget remains visible: no forced downward translation
        // and no symmetric clipping of valid on-page content.
        int cl=Math.max(0,(int)Math.ceil((left-contentLeft)/factor-1e-5f));
        int ct=Math.max(0,(int)Math.ceil((top-contentTop)/factor-1e-5f));
        int cr=Math.min(cw,(int)Math.floor((right-contentLeft)/factor+1e-5f));
        int cb=Math.min(ch,(int)Math.floor((s.capY-contentTop)/factor+1e-5f));
        if(cr<=cl||cb<=ct)return fallback;
        CellFit.Result r=centered(factor,cw,ch,pivotX,pivotY,titleY,gap,s,contentTop+cb*factor);
        return new Result(r,cl,ct,cr,cb,cl>0||ct>0||cr<cw||cb<ch);
    }
}
