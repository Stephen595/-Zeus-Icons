package local.zeus.icons;

import android.app.Activity;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import android.view.View;
import java.util.*;

final class Live {
    final HashMap<String,Integer> logs=new HashMap<>();
    private final WeakHashMap<View,Boolean> views=new WeakHashMap<>();
    final Recent recent=new Recent();
    final CellDecor cells=new CellDecor(this);
    final NativeResize nativeResize=new NativeResize();
    final Skin skin=new Skin();
    private Scales active=Scales.DEFAULT;
    boolean free;
    private boolean started;
    private int revision;
    private SharedPreferences cache;
    int drawer(){return active.allApps();}
    int tall(){return active.tall;}
    int track(View v,long id){
        if(Looper.myLooper()!=Looper.getMainLooper())return active.forId(id);
        views.put(v,Boolean.TRUE);
        if(!started){
            Context c=v.getContext().getApplicationContext();
            if(c!=null){
                started=true;
                try{start(c);}catch(Throwable e){Log.w(Hook.TAG,"live settings unavailable",e);}
            }
        }
        return active.forId(id);
    }
    volatile boolean badges=true;
    private void start(Context c){
        try {
            android.content.ContentResolver resolver=c.getContentResolver();
            android.database.ContentObserver observer=new android.database.ContentObserver(new Handler(Looper.getMainLooper())){
                @Override public void onChange(boolean self){
                    try{
                        badges=android.provider.Settings.Secure.getInt(resolver,"notification_badging",1)!=0;
                        Log.i(Hook.TAG,"launcher badges="+badges);
                        for(View view:new ArrayList<View>(views.keySet()))if(view!=null)view.invalidate();
                    }catch(RuntimeException e){Log.w(Hook.TAG,"badge setting unavailable",e);}
                }
            };
            observer.onChange(false);
            resolver.registerContentObserver(android.provider.Settings.Secure.getUriFor("notification_badging"),false,observer);
        }catch(RuntimeException e){Log.w(Hook.TAG,"badge observer unavailable",e);}
        Handler main=new Handler(Looper.getMainLooper());
        try{
            cache=c.getSharedPreferences("local.zeus.icons.v3",0);
            free=cache.getBoolean("free",false);
            active=new Scales(cache.getInt(Scales.DESK,115),cache.getInt(Scales.DOCK,115),cache.getInt(Scales.TALL,150),cache.getInt(Scales.RECENT,130),cache.getInt(Scales.DRAWER,0),cache.getInt(Scales.FOLDER,100),cache.getInt(Scales.WIDGET,100),cache.getBoolean(Scales.FREE_FOLDER,false),cache.getBoolean(Scales.FREE_WIDGET,false),cache.getBoolean(Scales.CROP_WIDGET,false));
            recent.change(active.recent);cells.change(active.folder,active.widget,active.freeFolder,active.freeWidget,active.cropWidget);
        }catch(Throwable e){Log.w(Hook.TAG,"cache unavailable",e);}
        BroadcastReceiver receiver=new BroadcastReceiver(){
            public void onReceive(Context context,Intent i){
                if(!Scales.ACTION.equals(i.getAction()))return;
                if(i.getBooleanExtra("reportOnly",false)){if(isOrderedBroadcast()){setResultCode(Activity.RESULT_OK);setResultExtras(cells.report());}return;}
                int edit=i.getIntExtra(NativeResize.COMMAND,0);
                if(edit!=0){if(nativeResize.request(c,edit)&&isOrderedBroadcast())setResultCode(Activity.RESULT_OK);return;}
                try{
                    Scales s=new Scales(i.getIntExtra(Scales.DESK,active.desk),i.getIntExtra(Scales.DOCK,active.dock),i.getIntExtra(Scales.TALL,active.tall),i.getIntExtra(Scales.RECENT,active.recent),i.getIntExtra(Scales.DRAWER,active.drawer),i.getIntExtra(Scales.FOLDER,active.folder),i.getIntExtra(Scales.WIDGET,active.widget),i.getBooleanExtra(Scales.FREE_FOLDER,active.freeFolder),i.getBooleanExtra(Scales.FREE_WIDGET,active.freeWidget),i.getBooleanExtra(Scales.CROP_WIDGET,active.cropWidget));
                    revision++;
                    free=i.getBooleanExtra("free",free);
                    skin.select(c,i.getStringExtra(Pack.KEY),i.getStringExtra(Picker.KEY));
                    refresh(s);
                    if(isOrderedBroadcast()){setResultCode(Activity.RESULT_OK);setResultExtras(cells.report());}
                }catch(Throwable e){Log.w(Hook.TAG,"apply failed",e);}
            }
        };
        try{
            IntentFilter f=new IntentFilter(Scales.ACTION);
            if(Build.VERSION.SDK_INT>=33)c.registerReceiver(receiver,f,Scales.PERMISSION,main,Context.RECEIVER_EXPORTED);
            else c.registerReceiver(receiver,f,Scales.PERMISSION,main);
        }catch(Throwable e){Log.w(Hook.TAG,"receiver unavailable",e);}
        // Never block a measurement on IPC or let a stale startup read undo Apply.
        new Thread(()->{
            Uri u=Uri.parse(Scales.URI);
            try(ContentProviderClient client=c.getContentResolver().acquireUnstableContentProviderClient(u)){
                if(client==null){Log.w(Hook.TAG,"using cached scales");return;}
                try(Cursor cur=client.query(u,null,null,null,null)){
                    if(cur!=null&&cur.moveToFirst()){
                        Scales s=new Scales(cur.getInt(0),cur.getInt(1),cur.getColumnCount()>2?cur.getInt(2):150,cur.getColumnCount()>6?cur.getInt(6):130,cur.getColumnCount()>7?cur.getInt(7):0,cur.getColumnCount()>8?cur.getInt(8):100,cur.getColumnCount()>9?cur.getInt(9):100,cur.getColumnCount()>10&&cur.getInt(10)!=0,cur.getColumnCount()>11&&cur.getInt(11)!=0,cur.getColumnCount()>12&&cur.getInt(12)!=0);
                        String selected=cur.getColumnCount()>3?cur.getString(3):"";
                        String overrides=cur.getColumnCount()>4?cur.getString(4):"{}";
                        boolean loose=cur.getColumnCount()>5&&cur.getInt(5)!=0;
                        main.post(()->{if(revision==0){free=loose;skin.select(c,selected,overrides);refresh(s);}});
                    }
                }
            }catch(Throwable e){Log.w(Hook.TAG,"using cached scales",e);}
        },"ZeusRead").start();
    }
    private void refresh(Scales s){
        active=s;recent.change(s.recent);cells.change(s.folder,s.widget,s.freeFolder,s.freeWidget,s.cropWidget);
        logs.clear();
        Log.i(Hook.TAG,"workspace="+s.desk+"% dock="+s.dock+"% tall="+s.tall+"% recents="+s.recent+"% drawer="+s.allApps()+"% free="+free);
        try{
            if(cache!=null)cache.edit().putBoolean("free",free).putInt(Scales.DESK,s.desk).putInt(Scales.DOCK,s.dock).putInt(Scales.TALL,s.tall).putInt(Scales.RECENT,s.recent).putInt(Scales.DRAWER,s.drawer).putInt(Scales.FOLDER,s.folder).putInt(Scales.WIDGET,s.widget).putBoolean(Scales.FREE_FOLDER,s.freeFolder).putBoolean(Scales.FREE_WIDGET,s.freeWidget).putBoolean(Scales.CROP_WIDGET,s.cropWidget).apply();
        }catch(Throwable e){Log.w(Hook.TAG,"cache write failed",e);}
        for(View v:new ArrayList<>(views.keySet())){
            if(v==null)continue;
            try{v.requestLayout();v.invalidate();}catch(Throwable e){Log.w(Hook.TAG,"layout failed",e);}
        }
    }
}
