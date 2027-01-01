package local.zeus.icons;
import android.content.*;
import android.database.*;
import android.net.Uri;

// Pack selection is shared only with the launcher or our own UID. No writable IPC endpoint.
public final class ConfigProvider extends ContentProvider {
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("scales",0);}
    static Scales read(Context c){
        SharedPreferences p=prefs(c);
        return new Scales(p.getInt(Scales.DESK,Scales.DEFAULT.desk),p.getInt(Scales.DOCK,Scales.DEFAULT.dock),p.getInt(Scales.TALL,Scales.DEFAULT.tall),p.getInt(Scales.RECENT,130),p.getInt(Scales.DRAWER,0),p.getInt(Scales.FOLDER,100),p.getInt(Scales.WIDGET,100),p.getBoolean(Scales.FREE_FOLDER,false),p.getBoolean(Scales.FREE_WIDGET,false),p.getBoolean(Scales.CROP_WIDGET,false));
    }
    public boolean onCreate(){return true;}
    public Cursor query(Uri uri,String[] columns,String where,String[] args,String sort){
        if(!Scales.URI.equals(uri.toString()))return null;
        Scales s=read(getContext());
        String selected="",custom="{}";
        if(Scales.HOME.equals(getCallingPackage())||android.os.Binder.getCallingUid()==android.os.Process.myUid()){selected=prefs(getContext()).getString(Pack.KEY,"");custom=prefs(getContext()).getString(Picker.KEY,"{}");}
        MatrixCursor c=new MatrixCursor(new String[]{Scales.DESK,Scales.DOCK,Scales.TALL,Pack.KEY,Picker.KEY,"free",Scales.RECENT,Scales.DRAWER,Scales.FOLDER,Scales.WIDGET,Scales.FREE_FOLDER,Scales.FREE_WIDGET,Scales.CROP_WIDGET});
        c.addRow(new Object[]{s.desk,s.dock,s.tall,selected,custom,prefs(getContext()).getBoolean("free",false)?1:0,s.recent,s.drawer,s.folder,s.widget,s.freeFolder?1:0,s.freeWidget?1:0,s.cropWidget?1:0});
        return c;
    }
    public String getType(Uri u){return null;}
    public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
