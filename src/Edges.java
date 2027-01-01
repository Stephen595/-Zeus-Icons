package local.zeus.icons;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.*;
import android.widget.TextView;
import android.util.Log;
import java.lang.reflect.*;
import java.util.*;
import de.robv.android.xposed.*;

final class Edges {
    private static int logged,cornerLog;
    static float radius(float value,android.graphics.RectF rect,Drawable d){
        if(rect==null||rect.width()<=0||rect.height()<=0)return value;
        float size=Math.max(rect.width(),rect.height());
        float base=Math.max(d.getIntrinsicWidth(),d.getIntrinsicHeight());
        if(base<=0)return value;
        float mix=Math.max(0f,Math.min(1f,(size/base-1.30f)/0.55f));
        return value*mix;
    }
    static void install(ClassLoader loader,Class<?> icon,Skin skin){
        ClosingPicture.install(loader); FolderMotion.install(loader,icon,skin);
        XposedBridge.hookAllMethods(icon,"onTouchEvent",new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                if(p.args.length==1&&p.args[0] instanceof android.view.MotionEvent&&
                   ((android.view.MotionEvent)p.args[0]).getActionMasked()==0&&!FolderMotion.eligible((TextView)p.thisObject))skin.prepare((TextView)p.thisObject);
            }
        });
        for(String name:new String[]{"FloatingIconLayer2","FloatingIconView2","FloatingIconView"}){
            try{
                Class<?> layer=loader.loadClass(Hook.HOME+".recents.views."+name);
                Field drawable=Hook.field(layer,"mDrawable");
                Map<Object,Boolean> managed=Collections.synchronizedMap(new WeakHashMap<>());
                Map<Object,int[]> targets=Collections.synchronizedMap(new WeakHashMap<>());
                if(!name.equals("FloatingIconView")){
                    for(Method m:layer.getDeclaredMethods()){
                        Class<?>[] types=m.getParameterTypes();
                        if(!m.getName().equals("init")||types.length!=11||types[2]!=Drawable.class)continue;
                        XposedBridge.hookMethod(m,new XC_MethodHook(){
                            protected void beforeHookedMethod(MethodHookParam p){
                                managed.remove(p.thisObject);targets.remove(p.thisObject);ClosingPicture.targets.remove(p.thisObject);FolderMotion.clearLayer(p.thisObject);
                                if(!(p.args[1] instanceof android.view.View))return;
                                android.view.View source=(android.view.View)p.args[1];
                                boolean folder=FolderMotion.eligible(source);
                                // Folder transitions use MIUI's original drawable, adaptive layers and app-card
                                // renderer. Only the screen geometry is corrected in FolderMotion.
                                if(folder){FolderMotion.rememberLayer(p.thisObject,source);return;}
                                if(!icon.isInstance(source))return;
                                if(skin.isShortcut((TextView)source)||skin.isTall((TextView)source))managed.put(p.thisObject,Boolean.TRUE);
                                Drawable d=skin.transition((TextView)source);
                                if(d!=null){
                                    Rect target=d.getBounds();if(target.width()>0&&target.height()>0){int[] wh={target.width(),target.height(),1024};targets.put(p.thisObject,wh);ClosingPicture.targets.put(p.thisObject,wh);}
                                    p.args[2]=d;
                                    if(logged++<10)Log.i(Hook.TAG,"preview source "+name);
                                }
                            }
                        });
                    }
                }
                boolean surface=name.equals("FloatingIconLayer2");
                Field clamp=surface?null:Hook.field(layer,"mIsClamp");
                if(surface){
                    XposedBridge.hookAllMethods(layer,"showSurfaceControl",new XC_MethodHook(){
                        protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                            if(FolderMotion.nativeLayer(p.thisObject))return;
                            if(p.args.length!=5||!(p.args[1] instanceof android.graphics.RectF)||!(p.args[2] instanceof Float))return;
                            Drawable d=(Drawable)drawable.get(p.thisObject);
                            if(FolderMotion.nativeLayer(p.thisObject)||!skin.owns(d))return;
                            // DEX: showSurfaceControl last parameter is shader-surface alpha; parameter 4 is real artwork alpha.
                            float shade=ClosingPicture.shade(p.thisObject);
                            if(shade<1f && p.args[4] instanceof Float){
                                float old=(Float)p.args[4];p.args[4]=old*shade;
                                ClosingPicture.seen("surface",old,shade);
                            }
                            float r=(Float)p.args[2];
                            float next=radius(r,(android.graphics.RectF)p.args[1],d);
                            if(next!=r&&cornerLog++<6)Log.i(Hook.TAG,"surface radius "+r+" -> "+next);
                            p.args[2]=next;
                        }
                    });
                    XposedBridge.hookMethod(Hook.method(layer,"getMIsClamp"),new XC_MethodHook(){
                        protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                            if(!FolderMotion.nativeLayer(p.thisObject)&&(managed.containsKey(p.thisObject)||skin.owns(drawable.get(p.thisObject))))p.setResult(false);
                        }
                    });
                }
                if(!surface){
                    if(name.equals("FloatingIconView2")){
                        Field clip=Hook.field(layer,"mClipPath");
                        // The native shade path is larger than transparent artwork. Trim only its strength on a confirmed return;
                        // preserve untargeted launcher effects and always put the shared Paint back before the next draw.
                        Field shadePaint=Hook.field(layer,"mShadePaint");
                        XposedBridge.hookMethod(Hook.method(layer,"drawCoverForeground",Canvas.class),new XC_MethodHook(){
                            protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                                float factor=ClosingPicture.shade(p.thisObject);if(factor>=1f)return;
                                Paint paint=(Paint)shadePaint.get(p.thisObject);if(paint==null)return;
                                int old=paint.getAlpha();if(old<=0)return;
                                p.setObjectExtra("ziShadeOriginal",old);paint.setAlpha(Math.round(old*factor));
                                ClosingPicture.seen("view",old/255f,factor);
                            }
                            protected void afterHookedMethod(MethodHookParam p)throws Throwable{
                                Object old=p.getObjectExtra("ziShadeOriginal");
                                if(old instanceof Integer)((Paint)shadePaint.get(p.thisObject)).setAlpha((Integer)old);
                            }
                        });
                        // On the last frames the artwork is already a complete, alpha-masked image. Don't
                        // paint MIUI's second foreground/badge on top of that same bitmap or extend it below.
                        Field drawIcon=Hook.field(layer,"mIsDrawIcon");
                        XposedBridge.hookMethod(Hook.method(layer,"draw",Canvas.class),new XC_MethodHook(){
                            private final RectF clipBounds=new RectF(),dest=new RectF();final float[] fit=new float[4];
                            private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
                            private int count;
                            protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                                Drawable d=(Drawable)drawable.get(p.thisObject);int[] target=targets.get(p.thisObject);
                                if(FolderMotion.nativeLayer(p.thisObject)||!drawIcon.getBoolean(p.thisObject)||target==null||!(d instanceof BitmapDrawable)||!skin.owns(d))return;
                                Path path=(Path)clip.get(p.thisObject);if(path==null||path.isEmpty())return;
                                path.computeBounds(clipBounds,true);
                                float ratio=Math.max(clipBounds.width()/target[0],clipBounds.height()/target[1]);
                                float shape=clipBounds.width()/clipBounds.height()/((float)target[0]/target[1]);
                                if(!(ratio>0.72f&&ratio<=1.23f&&shape>=.81f&&shape<=1.24f))return;
                                Bitmap b=((BitmapDrawable)d).getBitmap();if(b==null||b.isRecycled())return;
                                if(!IconFrame.fit(clipBounds.left,clipBounds.top,clipBounds.right,clipBounds.bottom,b.getWidth(),b.getHeight(),fit))return;
                                dest.set(fit[0],fit[1],fit[2],fit[3]);
                                Canvas c=(Canvas)p.args[0];paint.setAlpha(d.getAlpha());c.drawBitmap(b,null,dest,paint);
                                if(count++<5)Log.i(Hook.TAG,"single handoff "+dest+" ratio="+ratio);
                                p.setResult(null);
                            }
                        });
                        // The normal icon is already correct. Only constrain the window/shade overlay at handoff.
                        for(String pass:new String[]{"drawCoverForeground","drawWinBackForeground"}){
                            XposedBridge.hookMethod(Hook.method(layer,pass,Canvas.class),new XC_MethodHook(){
                                final RectF rect=new RectF();final float[] fit=new float[4];int log;
                                protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                                    Drawable d=(Drawable)drawable.get(p.thisObject);int[] target=targets.get(p.thisObject);
                                    if(FolderMotion.nativeLayer(p.thisObject)||target==null||!skin.owns(d))return;
                                    Path path=(Path)clip.get(p.thisObject);if(path==null||path.isEmpty())return;
                                    path.computeBounds(rect,true);
                                    float ratio=Math.max(rect.width()/target[0],rect.height()/target[1]);
                                    if(!(ratio>0&&ratio<1.65f))return;
                                    if(!IconFrame.fit(rect.left,rect.top,rect.right,rect.bottom,target[0],target[1],fit))return;
                                    if(log++<4)Log.i(Hook.TAG,"handoff "+pass+" ratio="+ratio);
                                    // The extra window is no longer needed once it has reached the icon.
                                    // Keep window-primary transitions intact and do not touch unrelated tasks.
                                    if(ratio<=1.18f){p.setResult(null);return;}
                                    Canvas c=(Canvas)p.args[0];int save=c.save();p.setObjectExtra("ziCanvasSave",save);
                                    c.clipPath(path);c.clipRect(fit[0],fit[1],fit[2],fit[3]);
                                }
                                protected void afterHookedMethod(MethodHookParam p){
                                    Object save=p.getObjectExtra("ziCanvasSave");if(save!=null)((Canvas)p.args[0]).restoreToCount((Integer)save);
                                }
                            });
                        }
                        XposedBridge.hookMethod(Hook.method(layer,"drawBackground",Canvas.class),new XC_MethodHook(){
                            private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
                            private final RectF rect=new RectF();
                            private int logged;
                            protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                                Drawable d=(Drawable)drawable.get(p.thisObject);
                                if(FolderMotion.nativeLayer(p.thisObject)||!(d instanceof BitmapDrawable)||!skin.owns(d))return;
                                Path path=(Path)clip.get(p.thisObject);
                                if(path==null||path.isEmpty())return;
                                path.computeBounds(rect,true);
                                float side=Math.max(rect.width(),rect.height());
                                if(side<1||Math.min(rect.width(),rect.height())<side*.83f)return;
                                Bitmap image=((BitmapDrawable)d).getBitmap();
                                if(image==null||image.isRecycled())return;
                                Canvas canvas=(Canvas)p.args[0];
                                int save=canvas.save();
                                try{
                                    canvas.clipPath(path);
                                    paint.setAlpha(d.getAlpha());
                                    canvas.drawBitmap(image,null,rect,paint);
                                    p.setResult(null);
                                    if(logged++<3)Log.i(Hook.TAG,"shape aligned "+rect);
                                }finally{canvas.restoreToCount(save);}
                            }
                        });
                    }
                    Field radiusField=Hook.field(layer,"mTaskCornerRadius");
                    XposedBridge.hookAllMethods(layer,"updateClipPath",new XC_MethodHook(){
                        protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                            Drawable d=(Drawable)drawable.get(p.thisObject);
                            if(FolderMotion.nativeLayer(p.thisObject)||!skin.owns(d))return;
                            Object last=p.args[p.args.length-1];
                            if(!(last instanceof android.graphics.RectF))return;
                            float r=radiusField.getFloat(p.thisObject),next=radius(r,(android.graphics.RectF)last,d);
                            if(next==r)return;
                            p.setObjectExtra("zeusRadius",r);
                            radiusField.setFloat(p.thisObject,next);
                            if(cornerLog++<6)Log.i(Hook.TAG,"view radius "+r+" -> "+next);
                        }
                        protected void afterHookedMethod(MethodHookParam p)throws Throwable{
                            Object saved=p.getObjectExtra("zeusRadius");
                            if(saved!=null)radiusField.setFloat(p.thisObject,(Float)saved);
                        }
                    });
                }
                XposedBridge.hookMethod(Hook.method(layer,"isNotFill"),new XC_MethodHook(){
                    protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                        if(FolderMotion.nativeLayer(p.thisObject)||!managed.containsKey(p.thisObject)&&!skin.owns(drawable.get(p.thisObject)))return;
                        if(clamp!=null)clamp.setBoolean(p.thisObject,false);
                        p.setResult(true);
                        if(logged++<10)Log.i(Hook.TAG,"skip edge fill "+name);
                    }
                });
                Log.i(Hook.TAG,"edge guard "+name);
            }catch(Throwable e){Log.w(Hook.TAG,"optional edge hook "+name,e);}
        }
    }
}

