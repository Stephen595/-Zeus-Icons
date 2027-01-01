package local.zeus.icons;

import android.graphics.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.widget.ImageView;
import java.lang.ref.WeakReference;
import java.lang.reflect.*;
import java.util.WeakHashMap;
import de.robv.android.xposed.*;

/** Keeps the native temporary closing folder and its real desktop counterpart at the same final size. */
final class FolderCloseMorph {
    private static final String P="com.miui.home.";
    private final CellDecor cells;
    private Method getClone,image,preview,buddy,isSimple;
    private Field cling,viewInfo,folmeField,simpleField;
    private final WeakHashMap<Object,Session> controllers=new WeakHashMap<>();
    private final WeakHashMap<View,Session> byDesktop=new WeakHashMap<>();
    private final WeakHashMap<Object,Session> byCling=new WeakHashMap<>();
    private int logs;
    private FolderCloseMorph(CellDecor c){cells=c;}
    private static final class Session{
        WeakReference<View> real,copy=new WeakReference<>(null);
        float bx,by,btx,bty,ax,ay,atx,aty,factor=1;
        boolean owned,nativeScaleOwned;WeakReference<Object> nativeCling=new WeakReference<>(null);float originalFolme,lastFolme,moduleFactor;
        Session(View v){real=new WeakReference<>(v);}
    }
    static void install(ClassLoader cl,CellDecor c){
        try{new FolderCloseMorph(c).start(cl);Log.i(Hook.TAG,"folder close handoff ready");}
        catch(Throwable e){Log.w(Hook.TAG,"folder close handoff unavailable",e);}
    }
    private void start(ClassLoader cl)throws Exception{
        Class<?> controller=cl.loadClass(P+"folder.FolderAnimController"), folder=cl.loadClass(P+"folder.FolderIcon"),
                clingClass=cl.loadClass(P+"folder.FolderCling"), item=cl.loadClass(P+"ItemIcon"),
                view=cl.loadClass(P+"folder.FolderView"), info=cl.loadClass(P+"folder.FolderInfo");
        cling=Hook.field(controller,"mFolderCling");getClone=Hook.method(clingClass,"getFolderAnimIcon");
        image=Hook.method(item,"getIconImageView");preview=Hook.method(folder,"getPreviewArray");
        viewInfo=Hook.field(view,"mInfo");buddy=Hook.method(info,"getBuddyIconView");
        folmeField=Hook.field(clingClass,"folmeDownScale");simpleField=Hook.field(controller,"mIsUseSimpleAnim");
        isSimple=Hook.method(controller,"isUseSimpleAnim",cl.loadClass(P+"folder.api.IFolderIcon"));
        XposedBridge.hookMethod(Hook.method(controller,"setupView",boolean.class,folder),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                try{
                    Session old=controllers.remove(p.thisObject);if(old!=null)restore(old,true);
                    if(Boolean.TRUE.equals(p.args[0])||!(p.args[1] instanceof View))return;
                    View real=(View)p.args[1],owned=cells.ownedFolderTarget(real);
                    if(owned==null)return;
                    Session s=new Session(real);controllers.put(p.thisObject,s);byDesktop.put(real,s);
                    if(Boolean.TRUE.equals(isSimple.invoke(p.thisObject,real)))return;
                    Object host=cling.get(p.thisObject);if(host==null)return;
                    float factor=owned.getScaleX(),base=folmeField.getFloat(host);
                    if(!FolderCloseMath.axis(base*factor,base*factor,0,0))return;
                    // initConversionRatioOfSizeIcons reads getFolmeScale during setupView.
                    // Give native animation the same uniform scale as the module-owned desktop content.
                    s.nativeCling=new WeakReference<>(host);s.moduleFactor=factor;s.originalFolme=folmeField.getFloat(host);
                    s.lastFolme=base*factor;s.nativeScaleOwned=true;byCling.put(host,s);folmeField.setFloat(host,s.lastFolme);
                }catch(Throwable ignored){}
            }
            protected void afterHookedMethod(MethodHookParam p){if(p.hasThrowable()){Session s=controllers.remove(p.thisObject);if(s!=null)restore(s,true);}}
        });
        XposedBridge.hookMethod(Hook.method(clingClass,"setFolmeScale",folder),new XC_MethodHook(){
            protected void afterHookedMethod(MethodHookParam p){
                Session s=byCling.get(p.thisObject);if(s==null||!s.nativeScaleOwned||s.real.get()!=p.args[0]||p.hasThrowable())return;
                try{
                    float stockScale=folmeField.getFloat(p.thisObject),desired=stockScale*s.moduleFactor;
                    if(!FolderCloseMath.axis(desired,desired,0,0))return;
                    // Stock always starts this method by reading the actual folder root, so
                    // applying the multiplier here cannot compound an earlier module value.
                    s.originalFolme=stockScale;s.lastFolme=desired;folmeField.setFloat(p.thisObject,desired);
                }catch(Throwable ignored){}
            }
        });
        XposedBridge.hookMethod(Hook.method(controller,"prepareFolderAnim",boolean.class,int[].class),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                if(Boolean.TRUE.equals(p.args[0]))return;
                try{
                    Session s=controllers.get(p.thisObject);if(s==null||simpleField.getBoolean(p.thisObject))return;
                    View real=s.real.get();Object tmp=getClone.invoke(cling.get(p.thisObject));
                    if(real==null||!(tmp instanceof View)||tmp==real)return;
                    View clone=(View)tmp;cells.refreshFolderHandoff(real);
                    if(cells.ownedFolderTarget(real)!=null&&s.nativeScaleOwned)align(s,real,clone);
                }catch(Throwable e){if(logs++<18)Log.w(Hook.TAG,"folder close stock fallback",e);}
            }
        });
        XposedBridge.hookMethod(Hook.method(view,"onCloseAnimationFinished"),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                try{
                    View real=realFromFolder(p.thisObject);if(real==null)return;
                    Session s=byDesktop.get(real);
                    cells.refreshFolderHandoff(real);
                    if(s!=null){View clone=s.copy.get();if(clone!=null&&logs++<50)
                        Log.i(Hook.TAG,"folder close final clone="+size(rect(imageView(clone)))+" desktop="+size(rect(imageView(real)))+" preview="+size(firstPreview(clone))+" -> "+size(firstPreview(real)));
                    }
                    p.setObjectExtra("zeusRealFolder",real);
                }catch(Throwable ignored){}
            }
            protected void afterHookedMethod(MethodHookParam p){
                Object obj=p.getObjectExtra("zeusRealFolder");if(!(obj instanceof View))return;
                View real=(View)obj;cells.refreshFolderHandoff(real);Session s=byDesktop.remove(real);
                if(s!=null){restore(s,false);}
                logReal("immediate",real);
                // One settled readback, not a continuous frame hook or artificial animation.
                real.postOnAnimation(()->{cells.refreshFolderHandoff(real);logReal("next-draw",real);});
                real.postDelayed(()->{logReal("settled",real);if(s!=null)restore(s,false);},160);
            }
        });
    }
    private View realFromFolder(Object fv)throws Exception{
        Object i=viewInfo.get(fv);Object v=i==null?null:buddy.invoke(i);return v instanceof View?(View)v:null;
    }
    private View imageView(View folder){
        try{Object v=image.invoke(folder);return v instanceof View?(View)v:null;}catch(Throwable ignored){return null;}
    }
    private View firstPreviewView(View folder){
        try{Object p=preview.invoke(folder);if(p instanceof ImageView[]){for(ImageView v:(ImageView[])p)if(v!=null&&v.getWidth()>0&&v.getHeight()>0)return v;} }
        catch(Throwable ignored){}
        return null;
    }
    private RectF firstPreview(View folder){return rect(firstPreviewView(folder));}
    private static RectF relativeRect(View v,View root){
        if(v==null||root==null||!v.isAttachedToWindow()||!root.isAttachedToWindow()||v.getWidth()<1||v.getHeight()<1)return null;
        Matrix from=new Matrix(),base=new Matrix(),inv=new Matrix();
        v.transformMatrixToGlobal(from);root.transformMatrixToGlobal(base);if(!base.invert(inv))return null;
        Matrix relative=new Matrix();relative.setConcat(inv,from);RectF r=new RectF(0,0,v.getWidth(),v.getHeight());relative.mapRect(r);return r;
    }
    private static RectF rect(View v){
        if(v==null||!v.isAttachedToWindow()||v.getWidth()<1||v.getHeight()<1)return null;
        Matrix m=new Matrix();v.transformMatrixToGlobal(m);float[] values=new float[9];m.getValues(values);
        if(!FolderCloseMath.axis(values[Matrix.MSCALE_X],values[Matrix.MSCALE_Y],values[Matrix.MSKEW_X],values[Matrix.MSKEW_Y]))return null;
        RectF r=new RectF(0,0,v.getWidth(),v.getHeight());m.mapRect(r);return r;
    }
    private static String size(RectF r){return r==null?"n/a":Math.round(r.width())+"x"+Math.round(r.height());}
    private boolean align(Session s,View real,View clone){
        if(s.owned)return true;
        View ri=imageView(real),ci=imageView(clone);RectF target=rect(ri),before=rect(ci);
        if(target==null||before==null||!(clone.getParent() instanceof View)||!clone.isAttachedToWindow())return false;
        float factor=FolderCloseMath.factor(before.width(),before.height(),target.width(),target.height());
        if(!Float.isFinite(factor)||Math.abs(factor-1f)>.15f)return false;
        Matrix inv=new Matrix(),p=new Matrix();((View)clone.getParent()).transformMatrixToGlobal(p);
        if(!p.invert(inv))return false;
        s.copy=new WeakReference<>(clone);s.bx=clone.getScaleX();s.by=clone.getScaleY();
        s.btx=clone.getTranslationX();s.bty=clone.getTranslationY();
        s.ax=s.bx*factor;s.ay=s.by*factor;s.atx=s.btx;s.aty=s.bty;
        if(!FolderCloseMath.axis(s.ax,s.ay,0,0))return false;
        s.owned=true;
        clone.setScaleX(s.ax);clone.setScaleY(s.ay);
        RectF now=rect(ci);
        if(now==null){restorePose(s,true);return false;}
        float[] offset={target.centerX()-now.centerX(),target.centerY()-now.centerY()};inv.mapVectors(offset);
        if(!FolderCloseMath.shift(offset[0],offset[1],target.width(),target.height())){restorePose(s,true);return false;}
        s.atx=s.btx+offset[0];s.aty=s.bty+offset[1];
        clone.setTranslationX(s.atx);clone.setTranslationY(s.aty);RectF result=rect(ci);
        if(result==null||!FolderCloseMath.matches(result.left,result.top,result.right,result.bottom,target.left,target.top,target.right,target.bottom)){
            restorePose(s,true);return false;
        }
        s.factor=factor;
        if(logs++<45)Log.i(Hook.TAG,"folder close aligned clone="+size(before)+" -> "+size(result)+" desktop="+size(target)+" centreDelta="+Math.round(result.centerX()-target.centerX())+","+Math.round(result.centerY()-target.centerY())+" preview="+size(firstPreview(clone))+"/"+size(firstPreview(real)));
        return true;
    }
    private static boolean eq(float a,float b){return Math.abs(a-b)<.002f;}
    private void restore(Session s,boolean force){
        View v=s.copy.get();
        if(!force&&v!=null&&v.isAttachedToWindow()&&v.getVisibility()==View.VISIBLE)return;
        Object host=s.nativeCling.get();if(s.nativeScaleOwned&&host!=null){try{if(eq(folmeField.getFloat(host),s.lastFolme))folmeField.setFloat(host,s.originalFolme);}catch(Throwable ignored){}byCling.remove(host);s.nativeScaleOwned=false;}
        restorePose(s,force);
    }
    private void restorePose(Session s,boolean force){
        View v=s.copy.get();if(v==null||!s.owned)return;
        if(!force&&v.isAttachedToWindow()&&v.getVisibility()==View.VISIBLE)return;
        if(eq(v.getScaleX(),s.ax))v.setScaleX(s.bx);if(eq(v.getScaleY(),s.ay))v.setScaleY(s.by);
        if(eq(v.getTranslationX(),s.atx))v.setTranslationX(s.btx);if(eq(v.getTranslationY(),s.aty))v.setTranslationY(s.bty);
        s.owned=false;
    }
    private void logReal(String phase,View real){
        if(logs++<50)Log.i(Hook.TAG,"folder close desktop "+phase+" background="+size(rect(imageView(real)))+" preview="+size(firstPreview(real))+" localBackground="+size(relativeRect(imageView(real),real))+" localPreview="+size(relativeRect(firstPreviewView(real),real)));
    }
}
