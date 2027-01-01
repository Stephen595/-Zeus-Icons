package local.zeus.icons;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.util.Log;
import android.util.LruCache;
import android.widget.TextView;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;

final class Skin {
    private static final class Replacement extends BitmapDrawable {
        final String key;
        Replacement(TextView v,Bitmap b,String k){super(v.getResources(),b);key=k;setFilterBitmap(true);}
    }
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final WeakHashMap<TextView,Boolean> seen=new WeakHashMap<>();
    private final Map<TextView,Replacement> bound=Collections.synchronizedMap(new WeakHashMap<>());
    private final Map<Bitmap,Boolean> images=Collections.synchronizedMap(new WeakHashMap<>());
    boolean isTall(TextView v){
        try{
            if(!big.isInstance(v))return false;
            Object t=bigItem.get(v);
            return info.isInstance(t)&&container.getLong(t)==-100L&&sx.getInt(t)==1&&sy.getInt(t)==2;
        }catch(Throwable ignored){return false;}
    }
    boolean isShortcut(TextView v){
        try{
            Object tag=v.getTag();
            return !big.isInstance(v)&&info.isInstance(tag)&&(Hook.drawer(v,tag)||Fit.area(container.getLong(tag),sx.getInt(tag),sy.getInt(tag))!=null);
        }catch(Throwable ignored){return false;}
    }

    boolean owns(Object d){
        return d instanceof Replacement || (d instanceof BitmapDrawable && images.containsKey(((BitmapDrawable)d).getBitmap()));
    }
    private final LruCache<String,Bitmap> ready=new LruCache<>(80);
    private final HashSet<String> loading=new HashSet<>(),missing=new HashSet<>();
    private Method component;
    private Field original,container,sx,sy,bigItem;
    private Class<?> info,big;
    private Map<String,Pack> packs=Collections.emptyMap();
    private volatile int generation;
    private int hits,anim;
    private String selected="",requested=null;
    private JSONObject overrides=new JSONObject();
    void bind(Class<?> info,Class<?> big,Field original,Field container,Field sx,Field sy)throws Exception{
        this.info=info;this.big=big;this.bigItem=Hook.field(big,"mInfo");this.original=original;this.container=container;this.sx=sx;this.sy=sy;
        component=Hook.method(info,"getComponentName");
    }
    void select(Context ctx,String pkg,String custom){
        String name=pkg==null?"":pkg;
        String config=custom==null?"{}":custom;
        String signature=name+"|"+config;
        if(signature.equals(requested))return;
        requested=signature;
        int g=++generation;
        worker.execute(()->{
            try{
                JSONObject settings=new JSONObject(config);
                Set<String> names=new HashSet<>();
                if(!name.isEmpty())names.add(name);
                Iterator<String> keys=settings.keys();
                while(keys.hasNext()){
                    String value=settings.optString(keys.next());
                    int ix=value.indexOf('/');
                    if(ix>0)names.add(value.substring(0,ix));
                }
                Map<String,Pack> next=new HashMap<>();
                for(String p:names)try{next.put(p,new Pack(ctx,p));}catch(Throwable e){Log.w(Hook.TAG,"pack unavailable",e);}
                main.post(()->{
                    if(g!=generation)return;
                    selected=name;packs=next;overrides=settings;loading.clear();missing.clear();hits=anim=0;
                    Log.i(Hook.TAG,"packs="+next.size()+" manual="+settings.length());
                    repaint();
                });
            }catch(Throwable e){Log.w(Hook.TAG,"invalid pack selection",e);}
        });
    }
    private void repaint(){
        for(TextView v:new ArrayList<>(seen.keySet()))if(v!=null&&v.isAttachedToWindow())sync(v);
    }
    private String key(TextView v)throws Exception{
        Object tag=v.getTag();
        if(!info.isInstance(tag)||(!Hook.drawer(v,tag)&&Fit.area(container.getLong(tag),sx.getInt(tag),sy.getInt(tag))==null))return null;
        ComponentName cn=(ComponentName)component.invoke(tag);
        if(cn==null)return null;
        String override=overrides.optString(cn.getPackageName(),"");
        if("-".equals(override))return null;
        int cut=override.indexOf('/');
        if(cut>0&&packs.containsKey(override.substring(0,cut)))return override;
        Pack p=packs.get(selected);
        String n=p==null?null:p.name(cn);
        return n==null?null:selected+"/"+n;
    }
    // Snapshot the drawable already clipped by Home, without the title or press overlay.

    private static final class Frame {
        final java.lang.ref.WeakReference<Drawable> source;
        final Bitmap image;
        final int width,height;
        Frame(Drawable d,Bitmap b,int w,int h){
            source=new java.lang.ref.WeakReference<>(d);image=b;width=w;height=h;
        }
    }
    private final Map<TextView,Frame> frames=Collections.synchronizedMap(new WeakHashMap<>());
    private int frameLog;
    Drawable transition(TextView v){
        Drawable custom=preview(v);
        if(custom!=null)return custom;
        try{
            if(!isShortcut(v)&&!isTall(v))return null;
            Drawable d=(Drawable)original.get(v);
            if(d==null)return null;
            Frame cached=frames.get(v);
            Rect r=d.copyBounds();
            int w=r.width(),h=r.height();
            if(w<=0||h<=0||w>768||h>768)return null;
            if(cached==null||cached.source.get()!=d||cached.width!=w||cached.height!=h){
                if(Looper.myLooper()!=Looper.getMainLooper())return null;
                Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                b.setDensity(v.getResources().getDisplayMetrics().densityDpi);
                Canvas c=new Canvas(b);c.translate(-r.left,-r.top);
                d.draw(c);
                if(Color.alpha(b.getPixel(w/2,h/2))==0&&Color.alpha(b.getPixel(w/3,h/3))==0)return null;
                cached=new Frame(d,b,w,h);
                frames.put(v,cached);images.put(b,true);
                if(frameLog++<5)Log.i(Hook.TAG,"shape snapshot "+w+"x"+h);
            }
            BitmapDrawable result=new BitmapDrawable(v.getResources(),cached.image);
            result.setBounds(0,0,w,h);result.setFilterBitmap(true);
            return result;
        }catch(Throwable ignored){return null;}
    }
    void prepare(TextView v){frames.remove(v);transition(v);}
    Drawable preview(TextView v){

        Replacement old=bound.get(v);
        Bitmap image=old==null?null:old.getBitmap();
        if(image==null)return null;
        try{
            if(old.getBounds().isEmpty())return null;
            BitmapDrawable copy=new BitmapDrawable(android.content.res.Resources.getSystem(),image);
            copy.setFilterBitmap(true);
            copy.setBounds(old.getBounds());
            if(anim++<6)Log.i(Hook.TAG,"pack preview "+copy.getBounds());
            return copy;
        }catch(Throwable e){return null;}
    }
    void sync(TextView v){
        if(component==null||Looper.myLooper()!=Looper.getMainLooper()||big.isInstance(v))return;
        try{
            seen.put(v,Boolean.TRUE);
            Drawable stock=(Drawable)original.get(v);
            if(stock==null)return;
            Drawable[] row=v.getCompoundDrawables();
            Drawable current=row[1];
            if(current!=stock&&!(current instanceof Replacement))return;
            String k=key(v);
            Replacement old=bound.get(v);
            Bitmap b=k==null?null:old!=null&&k.equals(old.key)?old.getBitmap():fetch(k);
            if(b==null){
                if(k!=null&&loading.contains(k)&&current instanceof Replacement&&!Hook.drawer(v,v.getTag()))return;
                bound.remove(v);
                if(current instanceof Replacement)v.setCompoundDrawables(row[0],stock,row[2],row[3]);
                return;
            }

            if(stock.getBounds().isEmpty())return;
            if(current instanceof Replacement&&((Replacement)current).getBitmap()==b&&current.getBounds().equals(stock.getBounds()))return;
            Replacement icon=new Replacement(v,b,k);
            icon.setBounds(stock.getBounds());
            images.put(b,Boolean.TRUE);
            bound.put(v,icon);
            v.setCompoundDrawables(row[0],icon,row[2],row[3]);
            if(hits++<5)Log.i(Hook.TAG,"pack applied "+icon.getBounds());
        }catch(Throwable e){if(hits++<5)Log.w(Hook.TAG,"pack bind failed",e);}
    }
    private Bitmap fetch(String key){
        Bitmap b=ready.get(key);
        if(b!=null||missing.contains(key)||!loading.add(key))return b;
        int cut=key.indexOf('/');
        Pack src=packs.get(key.substring(0,cut));
        final int g=generation;
        worker.execute(()->{
            if(g!=generation)return;
            Bitmap image=null;
            try{image=src.render(key.substring(cut+1),320);}catch(Throwable e){Log.w(Hook.TAG,"pack image skipped",e);}
            Bitmap result=image;
            main.post(()->{
                if(g!=generation)return;
                loading.remove(key);
                if(result==null)missing.add(key);else ready.put(key,result);
                for(TextView v:new ArrayList<>(seen.keySet()))try{
                    if(v!=null&&key.equals(key(v)))sync(v);
                }catch(Throwable ignored){}
            });
        });
        return null;
    }
}

