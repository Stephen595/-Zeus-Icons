package local.zeus.icons;
/** Solve a native grid icon's terminal transform around its actual pivot and inner icon rectangle. */
final class FolderGridEndpoint {
    final float sx,sy,tx,ty,stockW,stockH;
    private FolderGridEndpoint(float x,float y,float a,float b,float w,float h){sx=x;sy=y;tx=a;ty=b;stockW=w;stockH=h;}
    static FolderGridEndpoint fit(float rootL,float rootT,float pivotX,float pivotY,float iconL,float iconT,float iconW,float iconH,
                                  float oldX,float oldY,float oldTx,float oldTy,float targetL,float targetT,float targetR,float targetB){
        if(!finite(rootL,rootT,pivotX,pivotY,iconL,iconT,iconW,iconH,oldX,oldY,oldTx,oldTy,targetL,targetT,targetR,targetB)||
            iconW<4||iconH<4||iconW>1600||iconH>1600||oldX<.02f||oldY<.02f||oldX>3||oldY>3)return null;
        float sw=iconW*oldX,sh=iconH*oldY,sl=rootL+pivotX+oldX*(iconL-pivotX)+oldTx,st=rootT+pivotY+oldY*(iconT-pivotY)+oldTy;
        float dw=targetR-targetL,dh=targetB-targetT,rx=dw/sw,ry=dh/sh;
        if(!finite(rx,ry)||rx<.45f||ry<.45f||rx>2.2f||ry>2.2f||Math.abs(rx-ry)>.035f*Math.max(rx,ry))return null;
        if(Math.abs(targetL-sl)>Math.max(28,sw*.55f)||Math.abs(targetT-st)>Math.max(28,sh*.55f))return null;
        float x=dw/iconW,y=dh/iconH,tx=targetL-rootL-pivotX-x*(iconL-pivotX),ty=targetT-rootT-pivotY-y*(iconT-pivotY);
        if(!finite(x,y,tx,ty)||x<.02f||y<.02f||x>3||y>3||Math.abs(tx-oldTx)>Math.max(50,iconW*1.25f)||Math.abs(ty-oldTy)>Math.max(50,iconH*1.25f))return null;
        return new FolderGridEndpoint(x,y,tx,ty,sw,sh);
    }
    private static boolean finite(float... v){for(float f:v)if(!Float.isFinite(f))return false;return true;}
}
