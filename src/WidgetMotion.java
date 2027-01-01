package local.zeus.icons;

import android.content.Intent;
import android.content.IntentSender;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import java.lang.ref.Reference;
import java.lang.reflect.Method;
import de.robv.android.xposed.*;

/**
 * Preserve native widget transitions after visual enlargement.
 * No bitmap capture, RemoteViews inspection, synthetic start, flags, metadata or Intent changes.
 */
final class WidgetMotion {
    private static final String P="com.miui.home.";
    private static final String OLD="zeusWidgetMotionOld",ROUTE="zeusWidgetMotionRoute";
    private final CellDecor cells;
    private final ThreadLocal<View> nativeTarget=new ThreadLocal<>(),touchTarget=new ThreadLocal<>();
    private Method getTargetWidgetView,isUseTransition,getHost,getRoot,getEventView,getEventLaunch,getLaunchView;
    private int logs;
    private WidgetMotion(CellDecor c){cells=c;}

    static void install(ClassLoader cl,CellDecor c){
        WidgetMotion w=new WidgetMotion(c);
        try{w.start(cl);Log.i(Hook.TAG,"native widget transition routing ready");}
        catch(Throwable e){Log.w(Hook.TAG,"native widget transition routing unavailable",e);}
    }

    private void start(ClassLoader cl)throws Exception{
        Class<?> launcher=cl.loadClass(P+"launcher.BaseLauncher"),
            target=cl.loadClass(P+"launcher.anim.WidgetTypeAnimTarget"),
            launchTarget=cl.loadClass(P+"common.animate.LaunchAppAndBackHomeAnimTarget"),
            helper=cl.loadClass(P+"launcher.util.WidgetTypeIconAnimHelper"),
            wrapper=cl.loadClass(P+"launcher.widget.LauncherAppWidgetHostViewContainer"),
            event=cl.loadClass(P+"recents.event.WidgetClickEventInfo"),
            launchInfo=cl.loadClass(P+"launcher.util.WidgetTypeIconAnimHelper$LaunchAppWidgetViewInfo");
        getTargetWidgetView=Hook.method(launcher,"getTargetWidgetView");
        isUseTransition=Hook.method(target,"isUseTransitionAnimation");
        getRoot=Hook.method(target,"getTargetRootView");
        getHost=Hook.method(launchTarget,"getAnimTargetContainerView");
        getEventView=Hook.method(event,"getViewRef");
        getEventLaunch=Hook.method(event,"getLaunchAppWidgetViewInfo");
        getLaunchView=Hook.method(launchInfo,"getStartActivityWidgetView");
        XC_MethodHook touchScope=new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                if(!(p.thisObject instanceof View)||p.args.length!=1||!(p.args[0] instanceof MotionEvent))return;
                if(((MotionEvent)p.args[0]).getActionMasked()!=MotionEvent.ACTION_UP)return;
                p.setObjectExtra(OLD,touchTarget.get());p.setObjectExtra(ROUTE,Boolean.TRUE);
                View v=(View)p.thisObject;
                if(cells.ownedWidgetTarget(v)!=null)touchTarget.set(v);else touchTarget.remove();
            }
            protected void afterHookedMethod(MethodHookParam p){
                if(Boolean.TRUE.equals(p.getObjectExtra(ROUTE)))restoreThread(touchTarget,p.getObjectExtra(OLD));
            }
        };
        XposedBridge.hookMethod(Hook.method(wrapper,"dispatchTouchEvent",MotionEvent.class),touchScope);
        XC_MethodHook launchScope=new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                p.setObjectExtra(OLD,nativeTarget.get());
                try{
                    Object candidate=getTargetWidgetView.invoke(p.thisObject);
                    if(candidate instanceof View){
                        View v=(View)candidate,touched=touchTarget.get();
                        // Native current source is mandatory. If we also observed a synchronous
                        // actual widget touch, the two must agree; never guess from nearest geometry.
                        if((touched==null||touched==v)&&cells.ownedWidgetTarget(v)!=null)nativeTarget.set(v);
                        else nativeTarget.remove();
                    } // when nested stock methods clear their weak ref, retain outer exact scope
                }catch(Throwable ignored){nativeTarget.remove();}
            }
            protected void afterHookedMethod(MethodHookParam p){restoreThread(nativeTarget,p.getObjectExtra(OLD));}
        };
        XposedBridge.hookMethod(Hook.method(launcher,"startIntentSender",IntentSender.class,Intent.class,int.class,int.class,int.class,Bundle.class),launchScope);
        try{XposedBridge.hookMethod(Hook.method(launcher,"startActivity",Intent.class),launchScope);}catch(Throwable ignored){}
        try{XposedBridge.hookMethod(Hook.method(launcher,"startActivity",Intent.class,Bundle.class),launchScope);}catch(Throwable ignored){}
        XposedBridge.hookMethod(Hook.method(helper,"resetStartActivityExtraOptions",Intent.class,Rect.class,Bundle.class,event),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                try{route(p);}catch(Throwable e){if(logs++<24)Log.w(Hook.TAG,"widget route: stock fallback",e);}
            }
            protected void afterHookedMethod(MethodHookParam p){
                View v=(View)p.getObjectExtra(ROUTE);
                if(v==null||p.hasThrowable())return;
                try{
                    Object info=getEventLaunch.invoke(p.args[3]);
                    boolean selected=info!=null&&getLaunchView.invoke(info)==v;
                    if(logs++<40)Log.i(Hook.TAG,"widget route native event selected="+selected);
                }catch(Throwable ignored){}
            }
        });
        XC_MethodHook targetBounds=new XC_MethodHook(){
            protected void afterHookedMethod(MethodHookParam p){
                if(p.hasThrowable()||!(p.thisObject instanceof View)||!(p.getResult() instanceof Rect))return;
                try{
                    View root=(View)p.thisObject;View container=cells.ownedWidgetTarget(root);
                    if(container==null||!Boolean.TRUE.equals(isUseTransition.invoke(root)))return;
                    Object nativeHost=getHost.invoke(root);
                    if(!(nativeHost instanceof View))return;
                    Rect old=(Rect)p.getResult(),next=animationBounds(root,container,(View)nativeHost,old);
                    if(next!=null&&!old.equals(next)){
                        p.setResult(next);
                        if(logs++<50)Log.i(Hook.TAG,"widget native target geometry "+size(old)+" -> "+size(next));
                    }
                }catch(Throwable ignored){}
            }
        };
        for(String name:new String[]{"launcher.LauncherWidgetView","launcher.maml.MaMlWidgetView"}){
            try{XposedBridge.hookMethod(Hook.method(cl.loadClass(P+name),"getAnimTargetOriginalLocation"),targetBounds);}
            catch(Throwable e){Log.w(Hook.TAG,"optional widget target "+name,e);}
        }
    }

    private static void restoreThread(ThreadLocal<View> slot,Object old){
        if(old instanceof View)slot.set((View)old);else slot.remove();
    }
    private void route(XC_MethodHook.MethodHookParam p)throws Exception{
        if(Looper.myLooper()!=Looper.getMainLooper()||p.args.length!=4)return;
        View root=nativeTarget.get();
        if(root==null)return;
        View wrapper=cells.ownedWidgetTarget(root);
        if(wrapper==null||!root.isAttachedToWindow()||!root.isShown())return;
        if(!Boolean.TRUE.equals(isUseTransition.invoke(root))){if(logs++<40)Log.i(Hook.TAG,"widget route native gate=false");return;}
        if(p.args[3]==null)return;
        Object ref=getEventView.invoke(p.args[3]);
        if(ref instanceof Reference){
            Object sender=((Reference<?>)ref).get();
            if(sender instanceof View&&!isInside((View)sender,root))return; // different actual event
        }
        p.setObjectExtra(ROUTE,root);
        if(!(p.args[1] instanceof Rect)){if(logs++<40)Log.i(Hook.TAG,"widget route source absent, stock");return;}
        Rect source=(Rect)p.args[1];Rect visible=visibleScreen(wrapper);
        int[] loc=new int[2];root.getLocationOnScreen(loc);
        Rect stock=new Rect(loc[0],loc[1],loc[0]+root.getWidth(),loc[1]+root.getHeight());
        if(logs++<40)Log.i(Hook.TAG,"widget route native gate=true stock="+size(stock)+" visible="+size(visible)+" source="+size(source)+" contained="+stock.contains(source));
        WidgetRouteMath.Box repair=WidgetRouteMath.repair(box(stock),box(visible),box(source),true,true);
        if(repair!=null){
            // ONLY this helper's copied local routing argument. Native Intent's sourceBounds
            // object and all PendingIntent/launch flags are unchanged.
            p.args[1]=new Rect(repair.l,repair.t,repair.r,repair.b);
            if(logs++<40)Log.i(Hook.TAG,"widget route corrected "+size(source)+" -> "+size((Rect)p.args[1]));
        }
    }

    private static boolean isInside(View child,View owner){
        View v=child;while(v!=null){if(v==owner)return true;ViewParent p=v.getParent();v=p instanceof View?(View)p:null;}return false;
    }
    private static Matrix global(View v){Matrix m=new Matrix();v.transformMatrixToGlobal(m);return m;}
    private static Matrix relative(View v,View ancestor){
        if(!isInside(v,ancestor))return null;
        Matrix inv=new Matrix();if(!global(ancestor).invert(inv))return null;
        Matrix m=new Matrix();m.setConcat(inv,global(v));return m;
    }
    private static boolean simple(Matrix m,boolean identityScale){
        if(m==null)return false;float[] a=new float[9];m.getValues(a);
        float sx=a[Matrix.MSCALE_X],sy=a[Matrix.MSCALE_Y];
        return Float.isFinite(sx)&&Float.isFinite(sy)&&sx>0&&sy>0&&Math.abs(a[Matrix.MSKEW_X])<.015f&&Math.abs(a[Matrix.MSKEW_Y])<.015f&&
            (!identityScale||Math.abs(sx-1)<.015f&&Math.abs(sy-1)<.015f)&&Math.abs(sx-sy)<.015f;
    }
    private static RectF map(View v,Matrix m,boolean ownClip){
        if(v.getWidth()<=0||v.getHeight()<=0||!simple(m,false))return null;
        RectF r=new RectF(0,0,v.getWidth(),v.getHeight());
        Rect clip=ownClip?v.getClipBounds():null;
        if(clip!=null&&!r.intersect(new RectF(clip)))return null;
        m.mapRect(r);return r;
    }
    private static Rect visibleScreen(View wrapper){
        RectF mapped=map(wrapper,global(wrapper),true);if(mapped==null)return null;
        Rect shown=new Rect();if(!wrapper.getGlobalVisibleRect(shown)||!mapped.intersect(new RectF(shown)))return null;
        View root=wrapper.getRootView();float[] origin={0,0};global(root).mapPoints(origin);
        int[] at=new int[2];root.getLocationOnScreen(at);mapped.offset(at[0]-origin[0],at[1]-origin[1]);
        Rect r=new Rect((int)Math.ceil(mapped.left),(int)Math.ceil(mapped.top),(int)Math.floor(mapped.right),(int)Math.floor(mapped.bottom));
        return r.isEmpty()?null:r;
    }
    private static Rect animationBounds(View root,View wrapper,View host,Rect raw){
        if(raw==null||raw.isEmpty()||!isInside(host,wrapper))return null;
        // Only correct the module-owned change in dimensions. Keep native root's
        // origin convention, exclude transient ancestor spring scaling, fall back
        // when the widget host has another non-identity native transform.
        Matrix hw=relative(host,wrapper),hr=relative(host,root),wr=relative(wrapper,root);
        if(!simple(hw,true)||!simple(hr,false)||!simple(wr,false))return null;
        RectF full=map(host,hr,false),content=map(host,hr,true),clip=map(wrapper,wr,true);
        if(full==null||content==null||clip==null||!content.intersect(clip))return null;
        Rect r=new Rect(raw.left+Math.round(content.left-full.left),raw.top+Math.round(content.top-full.top),
            raw.left+Math.round(content.right-full.left),raw.top+Math.round(content.bottom-full.top));
        return r.isEmpty()?null:r;
    }
    private static WidgetRouteMath.Box box(Rect r){return r!=null?new WidgetRouteMath.Box(r.left,r.top,r.right,r.bottom):null;}
    private static String size(Rect r){return r==null?"none":r.width()+"x"+r.height();}
}
