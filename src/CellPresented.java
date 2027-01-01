package local.zeus.icons;

import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import java.util.Objects;

/** Passive geometry readback; does not draw, read bitmaps, touch inputs, or modify any view. */
final class CellPresented {
    final int scaleX,scaleY,visibleX,visibleY,baseW,baseH,visibleW,visibleH,probeW,probeH;
    final String probeClass;final float anchorX,anchorY;
    private CellPresented(int sx,int sy,int vx,int vy,int bw,int bh,int vw,int vh,int pw,int ph,String probe,float ax,float ay){
        scaleX=sx;scaleY=sy;visibleX=vx;visibleY=vy;baseW=bw;baseH=bh;visibleW=vw;visibleH=vh;probeW=pw;probeH=ph;probeClass=probe;anchorX=ax;anchorY=ay;
    }
    private static Matrix global(View v){Matrix m=new Matrix();v.transformMatrixToGlobal(m);return m;}
    private static RectF transformed(View v,Rect clip){
        RectF r=new RectF(0,0,v.getWidth(),v.getHeight());
        if(clip!=null&&!r.intersect(new RectF(clip)))return null;global(v).mapRect(r);return r;
    }
    private static RectF visible(View v,RectF outer){
        Rect r=new Rect();if(!v.getGlobalVisibleRect(r)||r.width()<1||r.height()<1)return null;
        RectF f=transformed(v,v.getClipBounds());
        if(f==null||!f.intersect(new RectF(r)))return null;
        if(outer!=null&&!f.intersect(outer))return null;
        return f;
    }
    private static View probe(View v,boolean folder){
        if(folder){
            int id=v.getResources().getIdentifier("icon_icon","id","com.miui.home");
            View owned=id==0?null:v.findViewById(id);
            if(owned!=null&&owned.isShown()&&owned.getWidth()>0&&owned.getHeight()>0)return owned;
        }else if(v instanceof ViewGroup){
            // Host geometry only; never inspect actual RemoteViews payload or image pixels.
            ViewGroup group=(ViewGroup)v;View best=null;long area=0;
            for(int i=0;i<group.getChildCount();i++){View c=group.getChildAt(i);long a=(long)c.getWidth()*c.getHeight();
                if(c.isShown()&&a>area){area=a;best=c;}}
            if(best!=null)return best;
        }
        return v;
    }
    static CellPresented sample(ViewGroup root,View target,boolean folder){
        if(root==null||target==null||target.getParent()!=root||!target.isShown()||target.getWidth()<1||target.getHeight()<1||
            !root.hasWindowFocus()||root.isPressed()||!root.isAttachedToWindow())return null;
        float[] p=new float[9];Matrix parent=global(root);parent.getValues(p);
        if(!PresentedMath.normalRoot(p[Matrix.MSCALE_X],p[Matrix.MSCALE_Y],p[Matrix.MSKEW_X],p[Matrix.MSKEW_Y]))return null;
        Matrix inv=new Matrix();if(!parent.invert(inv))return null;
        Matrix actual=new Matrix();actual.setConcat(inv,global(target));
        float[] a=new float[9];actual.getValues(a);
        float sx=PresentedMath.columnScale(a[Matrix.MSCALE_X],a[Matrix.MSKEW_Y]),sy=PresentedMath.columnScale(a[Matrix.MSKEW_X],a[Matrix.MSCALE_Y]);
        if(!Float.isFinite(sx)||!Float.isFinite(sy)||sx<=0||sy<=0||Math.abs(a[Matrix.MSKEW_X])>.015f||Math.abs(a[Matrix.MSKEW_Y])>.015f)return null;
        RectF shown=visible(target,null);if(shown==null)return null;
        View probe=probe(target,folder);RectF vp=visible(probe,shown);
        float[] centre={target.getWidth()*.5f,target.getHeight()*.5f};actual.mapPoints(centre);
        float dx=centre[0]-(target.getLeft()-root.getScrollX()+target.getWidth()*.5f),dy=centre[1]-(target.getTop()-root.getScrollY()+target.getHeight()*.5f);
        return new CellPresented(PresentedMath.pct(sx),PresentedMath.pct(sy),
            PresentedMath.shown(shown.width(),target.getWidth(),p[Matrix.MSCALE_X]),
            PresentedMath.shown(shown.height(),target.getHeight(),p[Matrix.MSCALE_Y]),
            target.getWidth(),target.getHeight(),Math.round(shown.width()),Math.round(shown.height()),
            vp!=null?Math.round(vp.width()):0,vp!=null?Math.round(vp.height()):0,probe.getClass().getSimpleName(),dx,dy);
    }
}
