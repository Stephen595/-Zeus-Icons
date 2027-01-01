package local.zeus.icons;
import android.view.*;
import android.widget.TextView;
import android.graphics.drawable.Drawable;
import java.util.WeakHashMap;
import de.robv.android.xposed.*;

final class Stable {
    private static final class Size {
        int base,percent,orientation,width,cell,screen;
        long id;
        float scale=1;boolean free;
    }
    private final WeakHashMap<View,Size> sizes=new WeakHashMap<>();
    private int events;
    int lock(TextView v,long id,int base,int percent,int candidate,int cell,boolean free){
        Size s=sizes.get(v);
        int orientation=v.getResources().getConfiguration().orientation;
        int screen=v.getResources().getConfiguration().screenWidthDp;
        if(s==null||s.base!=base||s.id!=id||s.percent!=percent||s.orientation!=orientation||s.screen!=screen||s.cell!=cell||s.free!=free){
            if(s==null)s=new Size();
            s.free=free;s.width=Fit.geometry(base,percent,candidate,free);s.base=base;s.id=id;s.percent=percent;s.orientation=orientation;s.screen=screen;s.cell=cell;
            sizes.put(v,s);
        }
        // Keep a stable layout footprint. Overflow is a view transform, never a giant bitmap.
        float scale=free&&percent>200?Math.max(1f,(float)((double)base*percent/100.0/s.width)):1f;
        if(scale!=s.scale||scale!=1f){
            s.scale=scale;
            if(v.getScaleX()!=scale)v.setScaleX(scale);
            if(v.getScaleY()!=scale)v.setScaleY(scale);
        }
        return s.width;
    }
    boolean has(View v){return sizes.containsKey(v);}
    void forget(TextView v){
        Size s=sizes.remove(v);
        if(s!=null&&s.scale!=1f){v.setScaleX(1);v.setScaleY(1);}
    }
    void install(Class<?> icon,Skin skin)throws Exception{
        XC_MethodHook hold=new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                if(sizes.containsKey((View)p.thisObject)){
                    if(events++<4)android.util.Log.i(Hook.TAG,"hold "+p.method.getName());
                    p.setResult(null);
                }
            }
        };
        XposedBridge.hookMethod(Hook.method(icon,"folmeDown"),hold);
        XposedBridge.hookMethod(Hook.method(icon,"folmeUp"),hold);
        XposedBridge.hookMethod(Hook.method(icon,"setIconDrawableScale",float.class),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                if(sizes.containsKey((View)p.thisObject))p.args[0]=1f;
            }
        });
        XposedBridge.hookMethod(Hook.method(icon,"resetIShortcutIcon",View.class),new XC_MethodHook(){
            protected void afterHookedMethod(MethodHookParam p){
                View v=(View)p.args[0];
                Size s=sizes.get(v);
                if(s!=null){v.setScaleX(s.scale);v.setScaleY(s.scale);}
            }
        });
        XposedBridge.hookMethod(Hook.method(icon,"getAnimTargetWidth"),new XC_MethodHook(){
            protected void afterHookedMethod(MethodHookParam p){
                View v=(View)p.thisObject;
                if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper()&&sizes.containsKey(v)&&events++<10)
                    android.util.Log.i(Hook.TAG,"animation width="+p.getResult()+" scale="+v.getScaleX());
            }
        });
        for(String name:new String[]{"getContentDrawable","getBackAnimPreviewDrawable","getIconDrawable"}){
            XposedBridge.hookMethod(Hook.method(icon,name),new XC_MethodHook(){
                protected void afterHookedMethod(MethodHookParam p){
                    if(p.hasThrowable()||p.getResult()==null)return;
                    TextView v=(TextView)p.thisObject;
                    if(FolderMotion.eligible(v))return;
                    Drawable d=name.equals("getBackAnimPreviewDrawable")&&skin.isTall(v)?skin.transition(v):skin.preview(v);
                    if(d!=null)p.setResult(d);
                }
            });
        }
    }
}
