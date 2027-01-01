package local.zeus.icons;
import android.graphics.RectF;
import android.util.Log;
import java.lang.reflect.*;
import java.util.*;
import de.robv.android.xposed.*;
/** Inside MiuiHome only: end-of-return frame geometry for our identified shortcut. */
final class ClosingPicture {
 static final Map<Object,int[]> targets=Collections.synchronizedMap(new WeakHashMap<>());
 static int logs,shadeLogs;
 static float shade(Object o){int[] st=targets.get(o);return st!=null&&st.length>2?st[2]/1024f:1f;}
 static void seen(String layer,float old,float factor){if(old>.005f && factor<.99f && shadeLogs++<12)Log.i(Hook.TAG,"close shade "+layer+" native="+old+" applied="+old*factor);}
 static void reset(Object[] vs){if(vs!=null)for(Object v:vs){int[] st=targets.get(v);if(st!=null&&st.length>2)st[2]=1024;}}

 static void install(ClassLoader cl){
    try{
       Class<?> local=cl.loadClass(Hook.HOME+".recents.anim.windowanim.LocalWindowAnimImplementor");
       Class<?> ctx=cl.loadClass(Hook.HOME+".recents.anim.windowanim.WindowAnimContext");
       Field context=Hook.field(local,"windowAnimContext");Method type=Hook.method(local,"getLastAnimType"),icons=Hook.method(ctx,"getFloatingIcons");
       XC_MethodHook result=new XC_MethodHook(){
          protected void beforeHookedMethod(MethodHookParam p){
            try{
                if(p.args.length!=5||!(p.args[0] instanceof RectF))return;
                Object[] views=(Object[])icons.invoke(context.get(p.thisObject));if(views==null)return;
                if(!"CLOSE_TO_HOME".equals(String.valueOf(type.invoke(p.thisObject)))){reset(views);return;}
                RectF frame=(RectF)p.args[0];int[] wh=null;
                for(Object v:views){int[] st=targets.get(v);if(st==null)continue;
                    float ratio=Math.max(frame.width()/st[0],frame.height()/st[1]);
                    if(st.length>2)st[2]=Math.round(1024*HandoffShade.factor(ratio));if(wh==null)wh=st;
                }if(wh==null)return;
                // The normal card shape during launch/recents remains native. Only the final return of a 1x1 icon is affected.
                if(Math.abs(wh[0]-wh[1])>2)return;
                RectF r=(RectF)p.args[0];float w=r.width(),h=r.height(),rh=r.height()/wh[1];if(!(w>0&&h>w*1.005f&&rh>.70f&&rh<1.95f&&w/wh[0]<1.4f))return;
                float mix=Math.max(0,Math.min(1,(1.95f-rh)/.57f));mix=mix*mix*(3-2*mix);
                float desired=w+(h-w)*(1-mix);RectF out=new RectF(r);
                // Keep the visual centre on the launcher spring, without changing its stored state or the actual app window.
                out.top=r.centerY()-desired*.5f;out.bottom=out.top+desired;p.args[0]=out;
                if(logs++<7)Log.i(Hook.TAG,"close fit "+(int)w+"x"+(int)h+" -> "+(int)w+"x"+(int)desired);
            }catch(Throwable ignored){}
          }
       };
       XposedBridge.hookAllMethods(local,"onAnimUpdate",result);
       try{Class<?> fast=cl.loadClass(Hook.HOME+".recents.anim.windowanim.FastLaunchLocalWindowAnimImplementor");XposedBridge.hookAllMethods(fast,"onAnimUpdate",result);}catch(Throwable ignored){}
    }catch(Throwable e){Log.w(Hook.TAG,"optional window handoff unavailable",e);}
 }
}
