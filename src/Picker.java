package local.zeus.icons;

import android.app.*;
import android.content.pm.*;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.text.*;
import android.view.*;
import android.widget.*;
import android.util.LruCache;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;

final class Picker {
    static final String KEY="overrides";
    final SettingsActivity a;
    final JSONObject choices;
    final Button open;
    final ExecutorService queue=Executors.newFixedThreadPool(2);
    final LruCache<String,Bitmap> thumbs=new LruCache<>(96);
    final HashMap<String,String> labels=new HashMap<>();
    final HashMap<String,Pack> opened=new HashMap<>();
    final HashMap<String,ResolveInfo> apps=new HashMap<>();
    List<String> packs;
    Picker(SettingsActivity a,String saved,Button open){
        this.a=a;this.open=open;
        JSONObject data;
        try{data=new JSONObject(saved);}catch(Exception e){data=new JSONObject();}
        choices=data;update();
        open.setOnClickListener(v->browse());
    }
    void update(){open.setText("Значки по приложениям  ·  "+choices.length());}
    void browse(){
        open.setEnabled(false);open.setText("Ищу приложения…");
        queue.execute(()->{
            ArrayList<String> ids=new ArrayList<>();
            try{
                PackageManager pm=a.getPackageManager();
                for(ResolveInfo ri:Pack.apps(pm)){
                    String id=ri.activityInfo.packageName;
                    if(!apps.containsKey(id))apps.put(id,ri);
                    labels.put(id,ri.loadLabel(pm).toString());
                }
                Iterator<String> keys=choices.keys();
                while(keys.hasNext()){String k=keys.next();labels.putIfAbsent(k,k);}
                ids.addAll(labels.keySet());
                ids.sort((x,y)->choices.has(x)==choices.has(y)?labels.get(x).compareToIgnoreCase(labels.get(y)):choices.has(x)?-1:1);
                packs=Pack.find(a);
                if(packs.remove(a.selected))packs.add(0,a.selected);
            }catch(Throwable ignored){packs=new ArrayList<>();}
            a.runOnUiThread(()->{
                if(a.isDestroyed())return;
                update();open.setEnabled(true);
                list("Приложения",ids,null,null);
            });
        });
    }
    void save(String id,String value){
        try{
            if(value==null)choices.remove(id);else choices.put(id,value);
            update();a.generation++;
            Toast.makeText(a,"Нажмите «Применить», чтобы сохранить выбор",Toast.LENGTH_SHORT).show();
        }catch(Exception ignored){}
    }
    void options(String id,Dialog parent){
        ArrayList<String> items=new ArrayList<>();
        items.add("Как в общем наборе");items.add("Штатный значок MiuiHome");
        for(String pkg:packs)items.add(Pack.label(a,pkg));
        new AlertDialog.Builder(a).setTitle(labels.get(id)).setItems(items.toArray(new String[0]),(d,n)->{
            if(n<2){save(id,n==0?null:"-");parent.dismiss();return;}
            String pkg=packs.get(n-2);
            queue.execute(()->{
                try{
                    Pack pack=new Pack(a,pkg);
                    ArrayList<String> names=pack.catalog();
                    a.runOnUiThread(()->{
                        if(!parent.isShowing())return;
                        parent.dismiss();list(labels.get(id),names,pack,id);
                    });
                }catch(Throwable e){a.runOnUiThread(()->Toast.makeText(a,"Не удалось открыть набор",Toast.LENGTH_SHORT).show());}
            });
        }).setNegativeButton("Отмена",null).show();
    }
    void list(String title,ArrayList<String> all,Pack pack,String target){
        boolean grid=pack!=null;
        Dialog dialog=new Dialog(a,ThemeUi.style(a.appearance));
        LinearLayout box=a.group(false);
        box.setBackgroundColor(a.BG);
        box.setOnApplyWindowInsetsListener((v,in)->{
            android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(i.left+a.dp(14),i.top+a.dp(8),i.right+a.dp(14),i.bottom);return in;
        });
        Button back=a.button("‹   "+title,a.BG,a.TEAL);back.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        back.setOnClickListener(v->dialog.dismiss());a.add(box,back,0);
        EditText search=new EditText(a);search.setSingleLine();search.setTextColor(a.INK);search.setHintTextColor(a.MUTED);search.setHint(grid?"Поиск по названию значка":"Название или пакет приложения");
        a.add(box,search,0);
        TextView count=a.label("",13,a.MUTED,false);a.add(box,count,4);
        GridView view=new GridView(a);view.setNumColumns(grid?4:1);
        view.setVerticalSpacing(a.dp(6));view.setHorizontalSpacing(a.dp(5));
        view.setPadding(0,a.dp(8),0,a.dp(10));view.setClipToPadding(false);
        box.addView(view,new LinearLayout.LayoutParams(-1,0,1));
        ArrayList<String> shown=new ArrayList<>(all);
        BaseAdapter adapter=new BaseAdapter(){
            public int getCount(){return shown.size();}
            public Object getItem(int i){return shown.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View recycled,ViewGroup parent){
                String key=shown.get(i);
                LinearLayout row=(LinearLayout)recycled;
                if(row==null){
                    row=a.group(!grid);row.setGravity(grid?Gravity.CENTER:Gravity.CENTER_VERTICAL);
                    row.setBackground(a.shape(a.SURFACE,14));row.setPadding(a.dp(6),a.dp(8),a.dp(6),a.dp(8));
                    ImageView img=new ImageView(a);int side=a.dp(grid?52:42);row.addView(img,side,side);
                    TextView text=a.label("",grid?11:15,a.INK,false);
                    text.setPadding(grid?0:a.dp(10),0,0,0);text.setMaxLines(grid?1:2);
                    text.setEllipsize(TextUtils.TruncateAt.END);row.addView(text,-1,-2);
                }
                ImageView img=(ImageView)row.getChildAt(0);
                TextView text=(TextView)row.getChildAt(1);
                text.setText(grid?key:labels.get(key)+(choices.has(key)?"  ✓":"")+"\n"+key);
                String manual=grid?"":choices.optString(key,"");
                String cacheKey=grid?pack.pkg+"/"+key:manual.contains("/")?manual:"app/"+key;
                img.setTag(cacheKey);img.setImageDrawable(null);
                Bitmap cached=thumbs.get(cacheKey);
                if(cached!=null)img.setImageBitmap(cached);
                else queue.execute(()->{
                    if(!cacheKey.equals(img.getTag()))return;
                    try{
                        Bitmap b=grid?pack.render(key,144):null;
                        if(!grid&&manual.contains("/")){
                            int split=manual.indexOf('/');
                            String source=manual.substring(0,split);
                            try{
                                Pack custom;
                                synchronized(opened){
                                    custom=opened.get(source);
                                    if(custom==null){custom=new Pack(a,source);opened.put(source,custom);}
                                }
                                b=custom.render(manual.substring(split+1),144);
                            }catch(Exception ignored){}
                        }
                        Drawable app=b==null&&!grid&&apps.containsKey(key)?apps.get(key).loadIcon(a.getPackageManager()):null;
                        final Bitmap image=b;
                        if(image!=null)thumbs.put(cacheKey,image);
                        a.runOnUiThread(()->{
                            if(!cacheKey.equals(img.getTag()))return;
                            if(image!=null)img.setImageBitmap(image);else img.setImageDrawable(app);
                        });
                    }catch(Throwable ignored){}
                });
                return row;
            }
        };
        view.setAdapter(adapter);
        view.setOnItemClickListener((p,v,i,k)->{
            String key=shown.get(i);
            if(!grid){options(key,dialog);return;}
            if(((ImageView)((ViewGroup)v).getChildAt(0)).getDrawable()==null)return;
            save(target,pack.pkg+"/"+key);dialog.dismiss();
        });
        String note=!grid&&packs.isEmpty()?"Установите иконпак, чтобы выбрать свою картинку. ":"";
        count.setText(note+"Всего: "+all.size());
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int i,int j,int k){}
            public void onTextChanged(CharSequence s,int i,int j,int k){}
            public void afterTextChanged(Editable s){
                String q=s.toString().trim().toLowerCase(Locale.ROOT);
                shown.clear();
                for(String k:all)if((grid?k:k+" "+labels.get(k)).toLowerCase(Locale.ROOT).contains(q))shown.add(k);
                adapter.notifyDataSetChanged();view.setSelection(0);count.setText(note+"Найдено: "+shown.size());
            }
        });
        dialog.getWindow().setDecorFitsSystemWindows(false);
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        dialog.setContentView(box);dialog.show();ThemeUi.bars(dialog.getWindow(),a.appearance);
    }
}
