package local.zeus.icons;

import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.widget.*;
import java.lang.ref.WeakReference;
import java.lang.reflect.*;
import java.util.WeakHashMap;
import de.robv.android.xposed.*;

/** Scope: real apps inside an open folder, and the clickable previews of closed 2x2 folders. */
final class FolderMotion {
    private static Class<?> previewClass,folderIcon,folderView,shortcut,shortcutInfo;
    private static Field container;
    private static Method buddy,iconBounds,launcherRoot,itemId,itemContainer,itemUser;
    private static boolean ready;
    private static int logs;
    private static final long TOUCH_MS=5000;
    private static final WeakHashMap<View,Touch> touches=new WeakHashMap<>();
    private static final java.util.LinkedHashMap<String,Touch> recent=new java.util.LinkedHashMap<>();
    private static final class Touch {
        WeakReference<Object> item;WeakReference<View> root;Rect box;long when,layout;String key;
        Touch(Object i,View r,Rect b,long layout,String key){item=new WeakReference<>(i);root=new WeakReference<>(r);box=new Rect(b);when=SystemClock.uptimeMillis();this.layout=layout;this.key=key;}
    }
    static void install(ClassLoader cl,Class<?> sc,Skin skin){
        try {
            shortcut=sc;previewClass=cl.loadClass(Hook.HOME+".folder.FolderPreviewIconView");
            folderIcon=cl.loadClass(Hook.HOME+".folder.FolderIcon");
            folderView=cl.loadClass(Hook.HOME+".folder.FolderView");
            shortcutInfo=cl.loadClass(Hook.HOME+".launcher.ShortcutInfo");
            container=Hook.field(cl.loadClass(Hook.HOME+".model.api.ItemInfo"),"container");
            buddy=Hook.method(previewClass,"getMBuddyInfo");iconBounds=Hook.method(shortcut,"getIconBounds",Rect.class);
            try{Class<?> data=cl.loadClass(Hook.HOME+".data.IItemInfo");itemId=data.getMethod("getId");itemContainer=data.getMethod("getContainer");itemUser=data.getMethod("getUserId");}catch(Throwable ignoredOptionalIdentity){}
            launcherRoot=Hook.method(cl.loadClass(Hook.HOME+".launcher.BaseLauncher"),"getRootView");
            ready=true;
            XC_MethodHook touch=new XC_MethodHook(){protected void beforeHookedMethod(MethodHookParam p){
                if(!(p.thisObject instanceof View)||p.args.length!=1||!(p.args[0] instanceof MotionEvent))return;
                View v=(View)p.thisObject;int action=((MotionEvent)p.args[0]).getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){
                    touches.remove(v);if(!eligible(v))return;
                    Rect r=liveRect(v,v.getRootView());Object item=item(v);
                    if(r!=null&&item!=null)save(v,item,v.getRootView(),r,layoutStamp(v));
                }else if(action==MotionEvent.ACTION_CANCEL)touches.remove(v);
            }};
            XposedBridge.hookAllMethods(previewClass,"onTouchEvent",touch);
            XposedBridge.hookAllMethods(shortcut,"onTouchEvent",touch);
            XC_MethodHook location=new XC_MethodHook(){protected void afterHookedMethod(MethodHookParam p){
                if(p.hasThrowable()||!(p.thisObject instanceof View)||!(p.getResult() instanceof Rect))return;
                View v=(View)p.thisObject;if(!eligible(v))return;
                Rect actual=rect(v,v.getRootView());if(actual==null)return;
                Rect before=(Rect)p.getResult();p.setResult(actual);
                if(logs++<24)Log.i(Hook.TAG,"folder transition target "+kind(v)+" stock="+before.width()+"x"+before.height()+" screen="+actual.width()+"x"+actual.height()+" centre="+actual.centerX()+","+actual.centerY());
            }};
            XposedBridge.hookMethod(Hook.method(previewClass,"getAnimTargetOriginalLocation"),location);
            XposedBridge.hookMethod(Hook.method(shortcut,"getAnimTargetOriginalLocation"),location);
            Class<?> launcher=cl.loadClass(Hook.HOME+".launcher.BaseLauncher");
            Class<?> anim=cl.loadClass(Hook.HOME+".common.animate.LaunchAppAndBackHomeAnimTarget");
            for(String k:new String[]{"FloatingIconUtils$Companion","FloatingIconView2$Companion"}){
                try{
                    Class<?> c=cl.loadClass(Hook.HOME+".recents.views."+k);
                    XposedBridge.hookMethod(Hook.method(c,"getLocationBoundsForView",launcher,anim,RectF.class),new XC_MethodHook(){
                        protected void afterHookedMethod(MethodHookParam p){
                            if(p.hasThrowable()||!(p.args[1] instanceof View)||!(p.args[2] instanceof RectF))return;
                            View v=(View)p.args[1];if(!eligible(v))return;
                            try {
                                Object root=launcherRoot.invoke(p.args[0]);if(!(root instanceof View))return;
                                Rect actual=rect(v,(View)root);if(actual==null)return;
                                RectF nativeBox=(RectF)p.args[2];float previousScale=p.getResult() instanceof Float?(Float)p.getResult():1;
                                // This helper returns bounds plus a separate scalar. We already mapped
                                // the entire hierarchy, so return unit scale to avoid counting the folder zoom twice.
                                if(previousScale>0f){nativeBox.set(actual);p.setResult(1f);} // scale==0 is the native world-rect path already fixed above
                                if(logs++<18)Log.i(Hook.TAG,"folder transition frame "+kind(v)+" screen="+actual.width()+"x"+actual.height()+" nativeScale="+previousScale);
                            }catch(Throwable ignored){}
                        }
                    });
                }catch(Throwable e){Log.w(Hook.TAG,"optional folder frame helper unavailable",e);}
            }
            traceWindow(cl);
            Log.i(Hook.TAG,"folder transitions ready; native artwork preserved");
        }catch(Throwable e){Log.w(Hook.TAG,"optional folder transition unavailable",e);}
    }
    private static Object item(View v){
        try{return previewClass.isInstance(v)?buddy.invoke(v):v.getTag();}
        catch(Throwable ignored){return null;}
    }
    private static boolean ancestor(View v,Class<?> cls){
        for(ViewParent p=v.getParent();p!=null;p=p.getParent())if(cls.isInstance(p))return true;
        return false;
    }
    static boolean eligible(View v){
        if(!ready||v==null||Looper.myLooper()!=Looper.getMainLooper()||!v.isAttachedToWindow())return false;
        try{
            if(previewClass.isInstance(v))return item(v)!=null&&ancestor(v,folderIcon);
            if(shortcut.isInstance(v)){
                Object i=item(v);
                return shortcutInfo.isInstance(i)&&container.getLong(i)>0&&ancestor(v,folderView);
            }
        }catch(Throwable ignored){}
        return false;
    }
    private static String kind(View v){return previewClass.isInstance(v)?"preview":"open";}
    private static Rect local(View v)throws Exception{
        if(previewClass.isInstance(v))return new Rect(0,0,v.getWidth(),v.getHeight());
        Rect r=new Rect();iconBounds.invoke(v,r);return r;
    }
    private static Rect liveRect(View v,View root){
        if(!eligible(v)||root==null||!root.isAttachedToWindow())return null;
        try{
            Rect original=local(v);if(original.isEmpty())return null;
            Matrix m=new Matrix(),base=new Matrix(),inv=new Matrix();
            v.transformMatrixToGlobal(m);root.transformMatrixToGlobal(base);if(!base.invert(inv))return null;
            Matrix relative=new Matrix();relative.setConcat(inv,m);float[] values=new float[9];relative.getValues(values);
            if(!FolderGeometry.valid(values[Matrix.MSCALE_X],values[Matrix.MSCALE_Y],values[Matrix.MSKEW_X],values[Matrix.MSKEW_Y]))return null;
            RectF r=new RectF(original);relative.mapRect(r);int[] box=FolderGeometry.round(r.left,r.top,r.right,r.bottom);
            return box==null?null:new Rect(box[0],box[1],box[2],box[3]);
        }catch(Throwable ignored){return null;}
    }
    // Layout identity ignores the launcher's temporary scale above the actual folder.
    // It changes when a folder moves/rebinds, a page scrolls, or its real user scale changes.
    private static long layoutStamp(View v){
        long h=17;boolean inner=true;View x=v;
        while(x!=null){
            h=h*31+x.getLeft();h=h*31+x.getTop();h=h*31+x.getWidth();h=h*31+x.getHeight();
            h=h*31+x.getScrollX();h=h*31+x.getScrollY();
            if(x!=v&&inner&&!folderIcon.isInstance(x)&&!folderView.isInstance(x)){
                h=h*31+Float.floatToIntBits(x.getScaleX());h=h*31+Float.floatToIntBits(x.getScaleY());
                h=h*31+Float.floatToIntBits(x.getTranslationX());h=h*31+Float.floatToIntBits(x.getTranslationY());
            }
            if(folderIcon.isInstance(x)||folderView.isInstance(x))inner=false;
            ViewParent p=x.getParent();x=p instanceof View?(View)p:null;
        }
        return h;
    }
    private static String key(View v,Object item){
        if(item==null)return null;
        try{
            long id=((Number)itemId.invoke(item)).longValue(),parent=((Number)itemContainer.invoke(item)).longValue();
            int user=((Number)itemUser.invoke(item)).intValue();
            return id>0?kind(v)+":"+id+":"+parent+":"+user:null;
        }catch(Throwable ignored){return null;}
    }
    private static void save(View v,Object i,View root,Rect actual,long stamp){
        String key=key(v,i);Touch t=new Touch(i,root,actual,stamp,key);touches.put(v,t);
        if(key!=null){recent.put(key,t);while(recent.size()>12)recent.remove(recent.keySet().iterator().next());}
    }
    private static boolean sameItem(Touch t,Object i,String k){return t.item.get()==i||k!=null&&k.equals(t.key);}
    private static Rect changeRoot(Rect canonicalBox,View from,View to){
        if(from==to)return new Rect(canonicalBox);
        try{
            Matrix a=new Matrix(),b=new Matrix(),inv=new Matrix();from.transformMatrixToGlobal(a);to.transformMatrixToGlobal(b);
            if(!b.invert(inv))return null;
            Matrix m=new Matrix();m.setConcat(inv,a);RectF r=new RectF(canonicalBox);m.mapRect(r);
            int[] p=FolderGeometry.round(r.left,r.top,r.right,r.bottom);
            return p==null?null:new Rect(p[0],p[1],p[2],p[3]);
        }catch(Throwable ignored){return null;}
    }
    static Rect rect(View v,View requestedRoot){
        if(!eligible(v)||requestedRoot==null)return null;
        // The native helper uses BaseLauncher.getRootView while the target getter uses View.getRootView.
        // Store one canonical root, otherwise alternating calls invalidate a correct pre-touch frame.
        View canonical=v.getRootView();Object i=item(v);String key=key(v,i);long stamp=layoutStamp(v),now=SystemClock.uptimeMillis();
        Touch t=touches.get(v);
        if(t!=null&&sameItem(t,i,key)&&t.root.get()==canonical&&
            (now-t.when<=TOUCH_MS||t.layout==stamp))return changeRoot(t.box,canonical,requestedRoot);
        Rect actual=liveRect(v,canonical);if(actual==null||i==null)return null;
        Touch p=key==null?null:recent.get(key);
        if(p!=null&&p.root.get()==canonical&&now-p.when<=TOUCH_MS&&
            (p.layout==stamp||FolderGeometry.near(actual.left,actual.top,actual.right,actual.bottom,p.box.left,p.box.top,p.box.right,p.box.bottom))){
            touches.put(v,p);return changeRoot(p.box,canonical,requestedRoot);
        }
        save(v,i,canonical,actual,stamp);
        return changeRoot(actual,canonical,requestedRoot);
    }
    /** Existing launcher-owned layer, observed passively. Never rasterise a folder icon here. */
    private static final java.util.Map<Object,Trace> nativeLayers=java.util.Collections.synchronizedMap(new WeakHashMap<>());
    private static final class Trace {
        final Rect anchor;final String kind;String phase="";int frame,lines;
        Trace(Rect r,String k){anchor=new Rect(r);kind=k;}
    }
    static void clearLayer(Object layer){nativeLayers.remove(layer);}
    static boolean nativeLayer(Object layer){return nativeLayers.containsKey(layer);}
    static void rememberLayer(Object layer,View source){
        Rect actual=rect(source,source.getRootView());if(actual==null)return;
        nativeLayers.put(layer,new Trace(actual,kind(source)));
        Log.i(Hook.TAG,"folder native layer "+kind(source)+" "+actual.width()+"x"+actual.height()+" centre="+actual.centerX()+","+actual.centerY());
    }
    private static void traceWindow(ClassLoader cl){
        try {
            Class<?> local=cl.loadClass(Hook.HOME+".recents.anim.windowanim.LocalWindowAnimImplementor");
            Class<?> context=cl.loadClass(Hook.HOME+".recents.anim.windowanim.WindowAnimContext");
            Field ctx=Hook.field(local,"windowAnimContext");Method type=Hook.method(local,"getLastAnimType"),icons=Hook.method(context,"getFloatingIcons");
            XC_MethodHook trace=new XC_MethodHook(){protected void afterHookedMethod(MethodHookParam p){
                if(p.hasThrowable()||p.args.length!=5||!(p.args[0] instanceof RectF))return;
                try{
                    Object[] layers=(Object[])icons.invoke(ctx.get(p.thisObject));if(layers==null)return;
                    String phase=String.valueOf(type.invoke(p.thisObject));RectF f=(RectF)p.args[0];
                    for(Object layer:layers){Trace t=nativeLayers.get(layer);if(t==null)continue;
                        if(!phase.equals(t.phase)){t.phase=phase;t.frame=0;t.lines=0;}
                        int index=++t.frame;float ratio=Math.max(f.width()/t.anchor.width(),f.height()/t.anchor.height());
                        if((index==1||index%12==0||ratio<1.12f&&t.lines<5)&&t.lines++<12){
                            Log.i(Hook.TAG,"folder native transition "+t.kind+" "+phase+" frame="+index+" actual="+Math.round(f.width())+"x"+Math.round(f.height())+" target="+t.anchor.width()+"x"+t.anchor.height()+" centreDelta="+Math.round(f.centerX()-t.anchor.centerX())+","+Math.round(f.centerY()-t.anchor.centerY()));
                        }
                    }
                }catch(Throwable ignored){}
            }};
            XposedBridge.hookAllMethods(local,"onAnimUpdate",trace);
            try{XposedBridge.hookAllMethods(cl.loadClass(Hook.HOME+".recents.anim.windowanim.FastLaunchLocalWindowAnimImplementor"),"onAnimUpdate",trace);}catch(Throwable ignored){}
        }catch(Throwable e){Log.w(Hook.TAG,"folder transition observation unavailable",e);}
    }
}
