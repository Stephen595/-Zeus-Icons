package local.zeus.icons;

import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.Rect;
import android.os.SystemClock;
import java.lang.ref.WeakReference;
import android.util.Log;
import android.view.View;
import android.view.ViewParent;
import android.widget.ImageView;
import java.lang.reflect.*;
import java.util.WeakHashMap;
import de.robv.android.xposed.*;

/** A close-only, per-preview endpoint correction. A fresh copy of the reset state is used
 * for each native temporary icon; the shared native state, spring timing and grid motion stay intact. */
final class FolderPreviewHandoff {
    private final CellDecor cells;
    private Field desktop,clone,launcher,reset,grid,desktopPreviews;
    private Method previews,screen,copyState,add,getValue,iconBounds;
    private Class<?> desktopIcon;
    private Constructor<?> stateCtor;
    private Object sx,sy,tx,ty;
    private int logs,gridLogs,traces;
    private final WeakHashMap<Object,Scope> scopes=new WeakHashMap<>();
    private final WeakHashMap<Object,GridTarget> gridTargets=new WeakHashMap<>();
    private static final class GridTarget { final Scope scope;final View view;final int index;GridTarget(Scope a,View b,int c){scope=a;view=b;index=c;} }
    private static final class Scope {
        final View real,temporary,screen;
        View grid,gridSample;Rect sampleBounds;int sampleIndex=-1;
        final ImageView[] actual,clones;
        int corrected,gridCorrected;
        Scope(View a,View b,View c,ImageView[] d,ImageView[] e){real=a;temporary=b;screen=c;actual=d;clones=e;}
    }
    private FolderPreviewHandoff(CellDecor c){cells=c;}
    static void install(ClassLoader cl,CellDecor c){
        try{new FolderPreviewHandoff(c).start(cl);Log.i(Hook.TAG,"folder preview close endpoints ready");}
        catch(Throwable e){Log.w(Hook.TAG,"folder preview close endpoints unavailable",e);}
    }
    private void start(ClassLoader cl)throws Exception{
        Class<?> ctrl=cl.loadClass("com.miui.home.folder.FolderAnimController"),folder=cl.loadClass("com.miui.home.folder.FolderIcon"),
            launcherApi=cl.loadClass("com.miui.home.temp_business_api.ILauncher"),state=cl.loadClass("miuix.animation.controller.AnimState"),
            cfg=cl.loadClass("miuix.animation.base.AnimConfig"),special=cl.loadClass("miuix.animation.base.AnimSpecialConfig"),
            property=cl.loadClass("miuix.animation.property.ViewProperty");
        desktop=Hook.field(ctrl,"mFolderDesktopIcon");clone=Hook.field(ctrl,"mFolderIconAnimView");
        launcher=Hook.field(ctrl,"mLauncher");reset=Hook.field(ctrl,"mResetState");
        grid=Hook.field(ctrl,"mAnimaFolderGridView");desktopPreviews=Hook.field(ctrl,"mDesktopImageViews");
        desktopIcon=cl.loadClass("com.miui.home.icon.DesktopIcon");iconBounds=Hook.method(desktopIcon,"getIconBounds",Rect.class);
        previews=Hook.method(folder,"getPreviewArray");screen=Hook.method(launcherApi,"getScreenContent");
        stateCtor=state.getDeclaredConstructor();stateCtor.setAccessible(true);
        copyState=Hook.method(state,"set",state);add=Hook.method(state,"add",Object.class,double.class);
        getValue=Hook.method(state,"getMapValue",Object.class);
        sx=Hook.field(property,"SCALE_X").get(null);sy=Hook.field(property,"SCALE_Y").get(null);
        tx=Hook.field(property,"TRANSLATION_X").get(null);ty=Hook.field(property,"TRANSLATION_Y").get(null);
        // The opened folder grid and temporary desktop miniature both participate in a
        // native close. On this firmware the grid icon is the visible shrinking layer.
        XposedBridge.hookMethod(Hook.method(ctrl,"preFolderGridAnim",boolean.class,int[].class),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                scopes.remove(p.thisObject);gridTargets.remove(p.thisObject);
                if(Boolean.TRUE.equals(p.args[0]))return;
                try{
                    Object a=desktop.get(p.thisObject),b=clone.get(p.thisObject),c=screen.invoke(launcher.get(p.thisObject)),d=grid.get(p.thisObject);
                    if(!(a instanceof View)||!(b instanceof View)||!(c instanceof View)||!(d instanceof View)||a==b)return;
                    View real=(View)a,temporary=(View)b,root=(View)c;
                    if(!real.isAttachedToWindow()||!descendant(real,root))return;
                    Object av=previews.invoke(a),bv=previews.invoke(b),nativeActual=desktopPreviews.get(p.thisObject);
                    if(!(av instanceof ImageView[])||!(bv instanceof ImageView[])||!(nativeActual instanceof ImageView[]))return;
                    ImageView[] aa=(ImageView[])av,bb=(ImageView[])bv,nn=(ImageView[])nativeActual;
                    if(aa.length!=bb.length||aa.length!=nn.length||aa.length==0||aa.length>32)return;
                    for(int i=0;i<aa.length;i++)if(aa[i]!=nn[i])return;
                    Scope scope=new Scope(real,temporary,root,aa,bb);scope.grid=(View)d;scopes.put(p.thisObject,scope);
                    if(gridLogs++<30)Log.i(Hook.TAG,"folder grid native close scope="+aa.length+" owner="+(cells.folderPreviewExpected(real,first(aa))!=null));
                }catch(Throwable e){if(gridLogs++<20)Log.w(Hook.TAG,"folder grid scope fallback",e);}
            }
            protected void afterHookedMethod(MethodHookParam p){
                Scope old=scopes.remove(p.thisObject);gridTargets.remove(p.thisObject);
                if(old!=null){if(gridLogs++<60)Log.i(Hook.TAG,"folder grid native close endpoints="+old.gridCorrected);if(old.gridSample!=null&&traces++<3)trace(old);}
            }
        });
        XposedBridge.hookMethod(Hook.method(ctrl,"setCloseGridItemAnim",int[].class,int.class,View.class,boolean.class,boolean.class),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                gridTargets.remove(p.thisObject);Scope scope=scopes.get(p.thisObject);
                if(scope==null||scope.grid==null||!(p.args[1] instanceof Integer)||!(p.args[2] instanceof View))return;
                int i=(Integer)p.args[1];View v=(View)p.args[2];
                if(i<0||i>=scope.actual.length||scope.actual[i]==null||!descendant(v,scope.grid)||!desktopIcon.isInstance(v))return;
                gridTargets.put(p.thisObject,new GridTarget(scope,v,i));
            }
            protected void afterHookedMethod(MethodHookParam p){gridTargets.remove(p.thisObject);}
        });
        XposedBridge.hookMethod(Hook.method(ctrl,"prepareGridIconSpringAnimation",View.class,state,cfg,special),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                GridTarget m=gridTargets.get(p.thisObject);if(m==null||p.args[0]!=m.view)return;
                try{
                    View v=m.view,actual=m.scope.actual[m.index];Object old=p.args[1];
                    if(!v.isAttachedToWindow()||!(v.getParent() instanceof View)||!actual.isAttachedToWindow())return;
                    Rect bound=new Rect();iconBounds.invoke(v,bound);if(bound.width()<4||bound.height()<4)return;
                    RectF desired=cells.folderPreviewExpected(m.scope.real,actual);
                    if(desired==null||!neutralizeWorkspace(desired,m.scope.screen))return;
                    View parent=(View)v.getParent();Matrix world=new Matrix(),back=new Matrix();parent.transformMatrixToGlobal(world);
                    if(!axis(world)||!world.invert(back))return;back.mapRect(desired);
                    float a=number(old,sx),b=number(old,sy),dx=number(old,tx),dy=number(old,ty),left=v.getLeft()-parent.getScrollX(),top=v.getTop()-parent.getScrollY();
                    FolderGridEndpoint plan=FolderGridEndpoint.fit(left,top,v.getPivotX(),v.getPivotY(),bound.left,bound.top,bound.width(),bound.height(),a,b,dx,dy,
                        desired.left,desired.top,desired.right,desired.bottom);
                    if(m.scope.gridSample==null){m.scope.gridSample=v;m.scope.sampleIndex=m.index;m.scope.sampleBounds=new Rect(bound);}
                    if(plan==null){float oldL=left+v.getPivotX()+a*(bound.left-v.getPivotX())+dx,oldT=top+v.getPivotY()+b*(bound.top-v.getPivotY())+dy;if(gridLogs++<48)Log.i(Hook.TAG,"folder grid endpoint skipped index="+m.index+" stock="+Math.round(bound.width()*a)+"x"+Math.round(bound.height()*b)+" wanted="+Math.round(desired.width())+"x"+Math.round(desired.height())+" delta="+Math.round(desired.left-oldL)+","+Math.round(desired.top-oldT));return;}
                    if(Math.abs(plan.sx-a)<.001f&&Math.abs(plan.sy-b)<.001f&&Math.abs(plan.tx-dx)<.5f&&Math.abs(plan.ty-dy)<.5f)return;
                    Object next=stateCtor.newInstance();copyState.invoke(next,old);
                    add.invoke(next,sx,(double)plan.sx);add.invoke(next,sy,(double)plan.sy);
                    add.invoke(next,tx,(double)plan.tx);add.invoke(next,ty,(double)plan.ty);
                    p.args[1]=next;m.scope.gridCorrected++;
                    if(gridLogs++<50)Log.i(Hook.TAG,"folder grid endpoint index="+m.index+" stock="+Math.round(plan.stockW)+"x"+Math.round(plan.stockH)+" -> "+Math.round(desired.width())+"x"+Math.round(desired.height())+" scale="+a+"->"+plan.sx+" shift="+Math.round(plan.tx-dx)+","+Math.round(plan.ty-dy));
                }catch(Throwable e){if(gridLogs++<25)Log.w(Hook.TAG,"folder grid native endpoint fallback",e);}
            }
        });
        XposedBridge.hookMethod(Hook.method(ctrl,"preFolderIconAnim",boolean.class),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                scopes.remove(p.thisObject);
                if(Boolean.TRUE.equals(p.args[0]))return;
                try{
                    Object a=desktop.get(p.thisObject),b=clone.get(p.thisObject),c=screen.invoke(launcher.get(p.thisObject));
                    if(!(a instanceof View)||!(b instanceof View)||!(c instanceof View)||a==b)return;
                    View real=(View)a,temporary=(View)b,root=(View)c;
                    if(!real.isAttachedToWindow()||!temporary.isAttachedToWindow()||!descendant(real,root))return;
                    Object av=previews.invoke(a),bv=previews.invoke(b);
                    if(!(av instanceof ImageView[])||!(bv instanceof ImageView[]))return;
                    ImageView[] aa=(ImageView[])av,bb=(ImageView[])bv;
                    if(aa.length!=bb.length||aa.length==0||aa.length>32)return;
                    Scope scope=new Scope(real,temporary,root,aa,bb);
                    scopes.put(p.thisObject,scope);
                    if(logs++<30)Log.i(Hook.TAG,"folder preview native close scope count="+aa.length+" owner="+(cells.folderPreviewExpected(real,first(aa))!=null));
                }catch(Throwable e){if(logs++<20)Log.w(Hook.TAG,"folder preview scope fallback",e);}
            }
            protected void afterHookedMethod(MethodHookParam p){
                Scope old=scopes.remove(p.thisObject);
                if(old!=null&&logs++<60)Log.i(Hook.TAG,"folder preview native close endpoints="+old.corrected);
            }
        });
        XposedBridge.hookMethod(Hook.method(ctrl,"prepareFolderIconSpringAnimation",View.class,state,cfg,special),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                Scope scope=scopes.get(p.thisObject);if(scope==null||!(p.args[0] instanceof ImageView))return;
                try{
                    Object old=p.args[1];
                    // DEX-confirmed stock close state only. Unknown custom state is untouched.
                    if(old!=reset.get(p.thisObject)||!is(old,sx,1)||!is(old,sy,1)||!is(old,tx,0)||!is(old,ty,0))return;
                    View v=(View)p.args[0];int index=-1;
                    for(int i=0;i<scope.clones.length;i++)if(scope.clones[i]==v){index=i;break;}
                    if(index<0||!descendant(v,scope.temporary)||!v.isAttachedToWindow()||v.getWidth()<4||v.getHeight()<4)return;
                    View actual=scope.actual[index];
                    if(actual==null||!descendant(actual,scope.real)||!actual.isAttachedToWindow())return;
                    RectF desired=cells.folderPreviewExpected(scope.real,actual);
                    if(desired==null||!neutralizeWorkspace(desired,scope.screen)||!(v.getParent() instanceof View))return;
                    View parent=(View)v.getParent();Matrix world=new Matrix(),back=new Matrix();parent.transformMatrixToGlobal(world);
                    if(!axis(world)||!world.invert(back))return;
                    back.mapRect(desired);
                    float left=v.getLeft()-parent.getScrollX(),top=v.getTop()-parent.getScrollY();
                    FolderPreviewPlan plan=FolderPreviewPlan.fit(left,top,v.getWidth(),v.getHeight(),v.getPivotX(),v.getPivotY(),
                        desired.left,desired.top,desired.right,desired.bottom);
                    if(plan==null){if(logs++<40)Log.i(Hook.TAG,"folder preview endpoint bounds skipped index="+index+" native="+v.getWidth()+"x"+v.getHeight()+" wanted="+Math.round(desired.width())+"x"+Math.round(desired.height())+" dx="+Math.round(desired.left-left)+" dy="+Math.round(desired.top-top));return;}
                    if(Math.abs(plan.scale-1)<.008f&&Math.abs(plan.tx)<1&&Math.abs(plan.ty)<1)return;
                    Object next=stateCtor.newInstance();copyState.invoke(next,old);
                    add.invoke(next,sx,(double)plan.scale);add.invoke(next,sy,(double)plan.scale);
                    add.invoke(next,tx,(double)plan.tx);add.invoke(next,ty,(double)plan.ty);
                    p.args[1]=next;scope.corrected++;
                    if(logs++<48)Log.i(Hook.TAG,"folder preview endpoint index="+index+" native="+v.getWidth()+"x"+v.getHeight()+" target="+Math.round(desired.width())+"x"+Math.round(desired.height())+" scale="+plan.scale+" shift="+plan.tx+","+plan.ty);
                }catch(Throwable e){if(logs++<22)Log.w(Hook.TAG,"folder preview native endpoint fallback",e);}
            }
        });
    }
    private float number(Object st,Object prop)throws Exception{Object a=getValue.invoke(st,prop);return a instanceof Number?((Number)a).floatValue():Float.NaN;}
    // Limited geometry-only trace of the three native layers over one transition.
    // No bitmap, drawable contents, labels, packages or persisted item identities.
    private void trace(Scope scope){
        View host=scope.gridSample;int i=scope.sampleIndex;
        if(host==null||i<0||scope.sampleBounds==null)return;
        WeakReference<View> gridRef=new WeakReference<>(host),desktopRef=new WeakReference<>(scope.actual[i]),cloneRef=new WeakReference<>(scope.clones[i]);
        Rect gridRect=new Rect(scope.sampleBounds);long start=SystemClock.uptimeMillis();
        host.postOnAnimation(new Runnable(){int n;public void run(){
            View g=gridRef.get(),d=desktopRef.get(),c=cloneRef.get();long dt=SystemClock.uptimeMillis()-start;
            if(n++%2==0)Log.i(Hook.TAG,"folder layer draw t="+dt+" grid="+layer(g,gridRect)+" temp="+layer(c,null)+" desktop="+layer(d,null));
            if(g!=null&&g.isAttachedToWindow()&&dt<550&&n<65)g.postOnAnimation(this);
        }});
    }
    private static String layer(View v,Rect inner){
        if(v==null||!v.isAttachedToWindow())return "gone";
        Matrix m=new Matrix();v.transformMatrixToGlobal(m);RectF r=inner==null?new RectF(0,0,v.getWidth(),v.getHeight()):new RectF(inner);m.mapRect(r);
        float alpha=1;View q=v;for(int i=0;i<24&&q!=null;i++){alpha*=q.getAlpha();if(q.getVisibility()!=View.VISIBLE)alpha=0;ViewParent p=q.getParent();q=p instanceof View?(View)p:null;}
        return Math.round(r.width())+"x"+Math.round(r.height())+"@"+Math.round(r.left)+","+Math.round(r.top)+"/"+Math.round(alpha*100);
    }
    private static View first(ImageView[] v){for(ImageView q:v)if(q!=null&&q.getWidth()>0&&q.getHeight()>0)return q;return null;}
    private boolean is(Object st,Object prop,float expected)throws Exception{Object a=getValue.invoke(st,prop);return a instanceof Number&&Math.abs(((Number)a).doubleValue()-expected)<.001;}
    private static boolean descendant(View v,View root){for(int i=0;v!=null&&i<32;i++){if(v==root)return true;ViewParent p=v.getParent();v=p instanceof View?(View)p:null;}return false;}
    private static boolean axis(Matrix m){float[] a=new float[9];m.getValues(a);return FolderCloseMath.axis(a[0],a[4],a[1],a[3]);}
    /** Normalize only the native home page zoom to its final identity. All other ancestors,
     * layout offsets and native translation are retained. */
    private static boolean neutralizeWorkspace(RectF r,View home){
        if(home==null||!home.isAttachedToWindow()||Math.abs(home.getRotation())>.001f||Math.abs(home.getRotationX())>.001f||Math.abs(home.getRotationY())>.001f)return false;
        Matrix global=new Matrix(),inverse=new Matrix(),localInverse=new Matrix();home.transformMatrixToGlobal(global);
        if(!axis(global)||!global.invert(inverse)||!home.getMatrix().invert(localInverse))return false;
        Matrix localTranslation=new Matrix();localTranslation.setTranslate(home.getTranslationX(),home.getTranslationY());
        Matrix withoutLocal=new Matrix();withoutLocal.setConcat(global,localInverse);
        Matrix neutral=new Matrix();neutral.setConcat(withoutLocal,localTranslation);
        Matrix correction=new Matrix();correction.setConcat(neutral,inverse);
        correction.mapRect(r);return r.width()>0&&r.height()>0;
    }
}
