package local.zeus.icons;

import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import java.lang.reflect.*;
import java.util.HashMap;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

public final class Hook implements IXposedHookLoadPackage {
    static final String HOME="com.miui.home", TAG="ZeusIcons";

    static Method method(Class<?> c,String n,Class<?>... args) throws Exception {
        Method m=c.getDeclaredMethod(n,args);
        m.setAccessible(true);
        return m;
    }
    static Field field(Class<?> c,String n) throws Exception {
        Field f=c.getDeclaredField(n);
        f.setAccessible(true);
        return f;
    }
    static boolean drawer(TextView v,Object tag){
        if(v.getClass().getName().equals(HOME+".launcher.AppIcon"))return true;
        if(tag!=null&&tag.getClass().getName().equals(HOME+".launcher.AppInfo"))return true;
        android.view.ViewParent p=v.getParent();
        for(int i=0;p!=null&&i<6;i++,p=p.getParent()){
            String name=p.getClass().getName();
            if(name.endsWith("AllAppsRecyclerView")||name.endsWith("AllAppsContainerView"))return true;
        }
        return false;
    }
    static final class Measure {
        final Object owner;
        final int width,height;
        final Measure previous;

        Measure(Object v,int x,int y,Measure old) {
            owner=v; previous=old;
            width=View.MeasureSpec.getMode(x)==0?0:View.MeasureSpec.getSize(x);
            height=View.MeasureSpec.getMode(y)==0?0:View.MeasureSpec.getSize(y);
        }
    }
    public void handleLoadPackage(LoadPackageParam p) {
        if(!HOME.equals(p.packageName)||!HOME.equals(p.processName))return;
        try {
            ClassLoader l=p.classLoader;
            Class<?> icon=l.loadClass(HOME+".launcher.ShortcutIcon");
            Class<?> info=l.loadClass(HOME+".launcher.ShortcutInfo");
            Class<?> item=l.loadClass(HOME+".model.api.ItemInfo");
            Class<?> dc=l.loadClass(HOME+".common.device.DeviceConfigs");
            Method width=method(dc,"getIconWidth"),height=method(dc,"getIconHeight");
            Method cell=method(dc,"getCellWidth"), content=method(icon,"getCellHeightPx",boolean.class);
            Method noWord=method(l.loadClass(HOME+".launcher.common.Utilities"),"isNoWordModel");
            Method hidden=method(icon,"getIsHideTitle");
            Method visible=method(icon,"getIconVisibility"),skip=method(icon,"getNeedToSkipUpdateIconDrawableSize");
            Method apply=method(icon,"applyCompoundDrawables",Drawable.class);
            Field w=field(icon,"mLauncherIconWidth"),h=field(icon,"mLauncherIconHeight"),d=field(icon,"mIconDrawable");
            Field container=field(item,"container"),sx=field(item,"spanX"),sy=field(item,"spanY");
            Method update=method(icon,"updateIconDrawableSize");
            java.util.WeakHashMap<View,int[]> previews=new java.util.WeakHashMap<>();
            try{
                Class<?> drag=l.loadClass(HOME+".launcher.DragView");
                Class<?> controller=l.loadClass(HOME+".launcher.DragController");
                Field dragContent=field(drag,"mContent");
                XposedBridge.hookMethod(method(controller,"createDragView",View.class,int.class,int.class,boolean.class,int.class,l.loadClass(HOME+".dragdrop.DragSource")),new XC_MethodHook(){
                    @Override protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                        if(!icon.isInstance(p.args[0]))return;
                        TextView src=(TextView)p.args[0];
                        if(drawer(src,src.getTag()))p.setObjectExtra("size",new int[]{w.getInt(src),h.getInt(src),0,0,0,0,0,0,0});
                    }
                    @Override protected void afterHookedMethod(MethodHookParam p)throws Throwable{
                        int[] size=(int[])p.getObjectExtra("size");
                        if(size==null||p.getResult()==null||size[0]<=0||size[1]<=0)return;
                        View copy=(View)dragContent.get(p.getResult());
                        if(!icon.isInstance(copy)||copy==p.args[0])return;
                        Drawable drawable=(Drawable)d.get(copy);
                        if(drawable==null)return;
                        Log.i(TAG,"drawer preview "+w.getInt(copy)+" -> "+size[0]);
                        previews.put(copy,size);
                        int offset=(size[1]-h.getInt(copy))/2;
                        size[2]=offset;
                        w.setInt(copy,size[0]);h.setInt(copy,size[1]);apply.invoke(copy,drawable);
                        copy.requestLayout();
                    }
                });
                // Keep a stationary long press aligned while MiuiHome animates its copy back.
                Class<?> updateListener=l.loadClass(HOME+".launcher.DragView$3");
                Field owner=field(updateListener,"this$0");
                XposedBridge.hookMethod(method(updateListener,"onAnimationUpdate",l.loadClass(HOME+".launcher.graphics.drawable.SpringLayerAnimator")),new XC_MethodHook(){
                    @Override protected void afterHookedMethod(MethodHookParam p)throws Throwable{
                        View dv=(View)owner.get(p.thisObject);
                        int[] state=previews.get(dragContent.get(dv));
                        if(state!=null&&state[5]==2){dv.setTranslationX(state[3]);dv.setTranslationY(state[4]);}
                    }
                });
                // Keep minor finger drift out of the preview position, while still running
                // the launcher's move handlers. Release once per gesture for a real drag.
                XposedBridge.hookMethod(method(drag,"move",android.util.Property.class,int.class),new XC_MethodHook(){
                    @Override protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                        int[] state=previews.get(dragContent.get(p.thisObject));
                        if(state==null||state[5]!=1)return;
                        int axis=p.args[0]==View.TRANSLATION_X?6:7;
                        int delta=(Integer)p.args[1]-state[axis];
                        if(Math.abs(delta)>state[8]){
                            state[5]=3;
                            return;
                        }
                        p.args[1]=state[axis];
                    }
                });
                XposedBridge.hookMethod(method(drag,"calcAndStartAnimate"),new XC_MethodHook(){
                    @Override protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                        int[] state=previews.get(dragContent.get(p.thisObject));
                        if(state==null||state[5]!=1)return;
                        View v=(View)p.thisObject;
                        float tolerance=state[8];
                        if(Math.abs(v.getTranslationX()-state[3])<=tolerance&&Math.abs(v.getTranslationY()-state[4])<=tolerance){
                            state[5]=2;
                            Log.i(TAG,"drawer stationary return");
                        }
                    }
                });
                XposedBridge.hookMethod(method(drag,"drawContent",android.graphics.Canvas.class),new XC_MethodHook(){
                    @Override protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                        int[] size=previews.get(dragContent.get(p.thisObject));
                        if(size==null||size[2]==0)return;
                        android.graphics.Canvas c=(android.graphics.Canvas)p.args[0];
                        p.setObjectExtra("saved",c.save());
                        View dv=(View)p.thisObject;
                        if(size[5]==0){
                            size[3]=Math.round(dv.getTranslationX());
                            size[4]=Math.round(dv.getTranslationY());
                            size[5]=1;
                        }
                        
                        c.translate(0,-size[2]);
                    }
                    @Override protected void afterHookedMethod(MethodHookParam p){
                        Integer saved=(Integer)p.getObjectExtra("saved");
                        if(saved!=null)((android.graphics.Canvas)p.args[0]).restoreToCount(saved);
                    }
                });
                XposedBridge.hookMethod(method(drag,"showWithAnim",float.class,float.class,int.class,int.class,int.class,int.class),new XC_MethodHook(){
                    @Override protected void beforeHookedMethod(MethodHookParam p)throws Throwable{
                        int[] state=previews.get(dragContent.get(p.thisObject));
                        if(state!=null){
                            View v=(View)p.thisObject;
                            state[3]=(Integer)p.args[4];state[4]=(Integer)p.args[5];
                            state[6]=(Integer)p.args[2];state[7]=(Integer)p.args[3];
                            state[8]=Math.round(14f*v.getResources().getDisplayMetrics().density);
                            state[5]=1;
                            p.args[0]=1f;p.args[1]=1f;
                        }
                    }
                });
            }catch(Throwable ex){Log.w(TAG,"preview hook unavailable",ex);}
            Live live=new Live();
            try {
                XposedBridge.hookMethod(method(icon,"folmeDown"),new XC_MethodHook(){
                    boolean logged;
                    @Override protected void beforeHookedMethod(MethodHookParam p){
                        TextView v=(TextView)p.thisObject;
                        if(drawer(v,v.getTag())){
                            p.setResult(null);
                            if(!logged){logged=true;Log.i(TAG,"drawer press scale suppressed");}
                        }
                    }
                });
            }catch(Throwable ex){Log.w(TAG,"drawer press hook unavailable",ex);}
            try {
                Class<?> render=l.loadClass(HOME+".IconMessageRender");
                Class<?> params=l.loadClass(HOME+".IconMessageRender$DrawParams");
                XposedBridge.hookMethod(method(render,"drawIconMessageBitmap",android.graphics.Canvas.class,params,float.class,float.class),new XC_MethodHook(){
                    @Override protected void beforeHookedMethod(MethodHookParam p){
                        if(!live.badges)p.setResult(null);
                    }
                });
            }catch(Throwable ex){Log.w(TAG,"badge hook unavailable",ex);}
            live.recent.install(l);
            live.cells.install(l); live.nativeResize.install(l); WidgetMotion.install(l,live.cells); FolderCloseMorph.install(l,live.cells); FolderPreviewHandoff.install(l,live.cells);
            Stable stable=new Stable();
            ThreadLocal<Measure> current=new ThreadLocal<>();
            XposedBridge.hookMethod(method(icon,"onMeasure",int.class,int.class),new XC_MethodHook(){
                @Override protected void beforeHookedMethod(MethodHookParam p){
                    current.set(new Measure(p.thisObject,(Integer)p.args[0],(Integer)p.args[1],current.get()));
                }
                @Override protected void afterHookedMethod(MethodHookParam p){
                    Measure m=current.get();
                    if(m==null||m.previous==null)current.remove();else current.set(m.previous);
                }
            });
            Class<?> big=l.loadClass(HOME+".launcher.bigicon.BigShortcutIcon");
            Field bigInfo=field(big,"mInfo");
            Method spec=method(dc,"getMiuiWidgetSizeSpec",int.class,int.class,boolean.class);
            Method pad=method(dc,"getMiuiWidgetPaddingTop");
            class SizeHook extends XC_MethodHook {
                final boolean tall; SizeHook(boolean t){tall=t;}
                final HashMap<String,Integer> logs=live.logs;
                boolean failed;
                final java.util.WeakHashMap<TextView,Object> tallIdentity=new java.util.WeakHashMap<>(); int tallWaits;
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    if(failed)return;
                    try {
                        TextView v=(TextView)param.thisObject;
                        if(big.isInstance(v)!=tall)return;
                        if(!tall&&!previews.isEmpty()&&previews.containsKey(v)){param.setResult(null);return;}
                        Object t=tall?bigInfo.get(v):v.getTag();
                        if(!info.isInstance(t))return;
                        long id=container.getLong(t);
                        int x=sx.getInt(t),y=sy.getInt(t);
                        boolean list=!tall&&drawer(v,t);
                        String area=list?"drawer":tall?(id==-100&&x==1&&y==2?"tall":null):Fit.area(id,x,y);
                        if(area==null){stable.forget(v);return;}
                        if((Integer)visible.invoke(v)==View.INVISIBLE||(Boolean)skip.invoke(v)){
                            if(tall&&stable.has(v)&&tallIdentity.get(v)==t){
                                // Stock BigShortcutIcon writes the default dimensions even while invisible.
                                // Retain the last measured 1x2 state only on the same bound item.
                                param.setResult(null);
                                if(tallWaits++<4)Log.i(TAG,"tall hold while hidden");
                            }
                            return;
                        }
                        Drawable drawable=(Drawable)d.get(v);
                        if(drawable==null)return;
                        int percent=live.track(v,id);
                        if(list)percent=live.drawer();
                        int base,bh;
                        if(tall){
                            percent=live.tall();
                            long packed=(Long)spec.invoke(null,x,y,true);
                            base=(int)(packed>>>32);
                            bh=(int)packed-(Integer)pad.invoke(null);
                        }else{base=(Integer)width.invoke(null);bh=(Integer)height.invoke(null);}
                        if(base<=0||bh<=0)return;
                        Measure m=current.get();
                        boolean measuring=m!=null&&m.owner==v;
                        int cw=measuring?m.width:v.getMeasuredWidth();
                        int ch=measuring?m.height:v.getMeasuredHeight();
                        if(cw<=0)cw=v.getMeasuredWidth();
                        if(ch<=0)ch=v.getMeasuredHeight();
                        if(cw<=0||ch<=0)return;
                        cw=Math.min(cw,(Integer)cell.invoke(null));
                        int ow=w.getInt(v),oh=h.getInt(v);
                        boolean hide=(Boolean)hidden.invoke(v)||(Boolean)noWord.invoke(null);
                        int title=hide?0:Math.max(0,(Integer)content.invoke(v,false)-oh);
                        if(!hide){
                            int lines=v.getMaxLines()==2?2:1;
                            title=Math.max(title,v.getLineHeight()*lines+Math.max(0,v.getCompoundDrawablePadding()));
                        }
                        int edge=Math.max(1,Math.round(v.getResources().getDisplayMetrics().density));
                        int aw=cw-v.getPaddingLeft()-v.getPaddingRight()-2*edge;
                        int ah=ch-title-2*(edge+Math.max(0,v.getPaddingBottom()));
                        int nw=Fit.width(base,bh,percent,aw,ah);
                        nw=stable.lock(v,list?Long.MIN_VALUE:id,base,percent,nw,(Integer)cell.invoke(null),live.free);
                        int nh=Math.max(1,Math.round((float)bh*nw/base));
                        if(tall)tallIdentity.put(v,t);
                        android.graphics.Rect bounds=drawable.getBounds();
                        if(ow!=nw||oh!=nh||(tall&&(bounds.width()!=nw||bounds.height()!=nh))){
                            try {
                                w.setInt(v,nw); h.setInt(v,nh);
                                apply.invoke(v,drawable);
                            }catch(Throwable ex){
                                w.setInt(v,ow); h.setInt(v,oh);
                                throw ex;
                            }
                        }
                        param.setResult(null);
                        if(!tall)live.skin.sync(v);
                        if(measuring){
                            Integer count=logs.get(area);
                            if(count==null||count<6){
                                logs.put(area,count==null?1:count+1);
                                Log.i(TAG,area+" height="+bh+"->"+nh+" container="+id+" "+base+" -> "+nw+" px, target="+
                                    Math.round(base*(percent/100f))+" cell="+cw+"x"+ch+" title="+title+
                                    " available="+aw+"x"+ah+" bounds="+drawable.getBounds());
                            }
                        }
                    }catch(Throwable ex){
                        failed=true;
                        Log.e(TAG,"using stock method",ex);
                    }
                }
            }
            XposedBridge.hookMethod(update,new SizeHook(false));
            XposedBridge.hookMethod(method(big,"updateIconDrawableSize"),new SizeHook(true));
            try{
                live.skin.bind(info,big,d,container,sx,sy);
                stable.install(icon,live.skin);
                Edges.install(l,icon,live.skin);
                XposedBridge.hookMethod(apply,new XC_MethodHook(){
                    @Override protected void afterHookedMethod(MethodHookParam p){
                        live.skin.sync((TextView)p.thisObject);
                    }
                });
            }catch(Throwable ex){Log.w(TAG,"pack hook unavailable",ex);}
            Log.i(TAG,"installed v7.1 workspace + dock + tall + packs");
        }catch(Throwable ex){Log.e(TAG,"hook unavailable",ex);}
    }
}

