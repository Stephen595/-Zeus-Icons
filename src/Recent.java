package local.zeus.icons;

import android.view.*;
import android.widget.ImageView;
import android.util.Log;
import android.os.Looper;
import java.lang.reflect.*;
import java.util.*;
import de.robv.android.xposed.*;

final class Recent {
    private final WeakHashMap<ImageView,Boolean> images=new WeakHashMap<>();
    private int percent=130, logs;
    void change(int p){
        percent=p;logs=0;
        for(ImageView v:new ArrayList<>(images.keySet()))if(v!=null)apply(v);
    }
    private void apply(ImageView v){
        float factor=percent/100f;
        if(v.getScaleX()!=factor)v.setScaleX(factor);
        if(v.getScaleY()!=factor)v.setScaleY(factor);
        if(v.getVisibility()==View.VISIBLE&&v.getWidth()>0&&v.getDrawable()!=null&&logs++<5)
            Log.i(Hook.TAG,"recents "+v.getWidth()+" -> "+Math.round(v.getWidth()*v.getScaleX())+" px ("+percent+"%)");
    }
    private void track(ImageView v){
        if(v==null)return;
        if(images.put(v,Boolean.TRUE)==null){
            v.addOnLayoutChangeListener((view,l,t,r,b,ol,ot,or,ob)->apply((ImageView)view));
        }
        apply(v);
    }
    void install(ClassLoader loader){
        try{
            Class<?> header=loader.loadClass("com.miui.home.recents.views.TaskViewHeader");
            Field primary=Hook.field(header,"mIconView"),secondary=Hook.field(header,"mSecIconView");
            XC_MethodHook after=new XC_MethodHook(){
                protected void afterHookedMethod(MethodHookParam p){
                    if(p.hasThrowable()||Looper.myLooper()!=Looper.getMainLooper())return;
                    try{
                        track((ImageView)primary.get(p.thisObject));
                        track((ImageView)secondary.get(p.thisObject));
                    }catch(Throwable ex){Log.w(Hook.TAG,"recent icon skipped",ex);}
                }
            };
            for(String n:new String[]{"onFinishInflate","onTaskDataLoaded","bindToTask","resetViewState"})
                XposedBridge.hookAllMethods(header,n,after);
            Log.i(Hook.TAG,"recent headers ready");
        }catch(Throwable e){Log.w(Hook.TAG,"recent header unavailable",e);}
    }
}
