package local.zeus.icons;
/** Pure geometry for replacing the stock miniature endpoint, without changing its spring. */
final class FolderPreviewPlan {
    final float scale,tx,ty;
    private FolderPreviewPlan(float s,float x,float y){scale=s;tx=x;ty=y;}
    static FolderPreviewPlan fit(float left,float top,float width,float height,float px,float py,
                                 float wantLeft,float wantTop,float wantRight,float wantBottom){
        if(!finite(left,top,width,height,px,py,wantLeft,wantTop,wantRight,wantBottom)||width<4||height<4||
            width>1000||height>1000||px<-width||px>2*width||py<-height||py>2*height)return null;
        float a=(wantRight-wantLeft)/width,b=(wantBottom-wantTop)/height;
        if(!finite(a,b)||a<.45f||b<.45f||a>2.2f||b>2.2f||Math.abs(a-b)>.025f*Math.max(a,b))return null;
        if(Math.abs(wantLeft-left)>Math.max(14f,width*.45f)||Math.abs(wantTop-top)>Math.max(14f,height*.45f))return null;
        float s=(a+b)*.5f,x=wantLeft-left-(1-s)*px,y=wantTop-top-(1-s)*py;
        if(!finite(x,y)||Math.abs(x)>width*1.25f||Math.abs(y)>height*1.25f)return null;
        return new FolderPreviewPlan(s,x,y);
    }
    private static boolean finite(float... v){for(float f:v)if(!Float.isFinite(f))return false;return true;}
}
