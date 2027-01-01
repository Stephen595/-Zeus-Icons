package local.zeus.icons;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.Toast;
import java.lang.reflect.*;
import java.util.ArrayList;

/**
 * Opens an existing MiuiHome size editor after the user picks a specific item.
 * Does not call model/DB/occupancy mutations and never synthesizes resize deltas.
 */
final class NativeResize {
    static final String COMMAND="nativeResize";
    static final int FOLDERS=1,WIDGETS=2;
    private static final String P="com.miui.home.";
    private final Handler main=new Handler(Looper.getMainLooper());
    private Method getLauncher,isNormal,getWorkspace,currentLayout,notScrolling,isDragAnim,isFolder,
        isEditing,isPreview,isSheet,getDragController,isDragging,getDragLayer,beingResized,
        folderEditor,widgetEditor,folderInfo,widgetInfo,providerInfo;
    private Field normal,spanX,spanY,container;
    private Class<?> folder,widget,cell,folderModel;
    private boolean ready;
    private int generation;
    void install(ClassLoader cl){
        try {
            Class<?> app=cl.loadClass(P+"launcher.Application"),
                launcher=cl.loadClass(P+"launcher.BaseLauncher"),
                state=cl.loadClass(P+"launcher.LauncherState"),
                space=cl.loadClass(P+"launcher.Workspace"),
                drag=cl.loadClass(P+"launcher.SuperDraglayer"),
                item=cl.loadClass(P+"model.api.ItemInfo");
            cell=cl.loadClass(P+"launcher.CellLayout");
            folder=cl.loadClass(P+"folder.FolderIcon");
            widget=cl.loadClass(P+"launcher.LauncherWidgetView");
            folderModel=cl.loadClass(P+"model.api.IFolderInfo");
            getLauncher=Hook.method(app,"getLauncher");
            normal=Hook.field(state,"NORMAL");
            isNormal=Hook.method(launcher,"isInState",state);
            getWorkspace=Hook.method(launcher,"getWorkspace");
            currentLayout=Hook.method(space,"getCurrentCellLayout");
            notScrolling=Hook.method(space,"isTouchStateNotInScroll");
            isDragAnim=Hook.method(launcher,"isDragAnimRunning");
            isFolder=Hook.method(launcher,"isFolderOpened");
            isEditing=Hook.method(launcher,"isInEditing");
            isPreview=Hook.method(launcher,"isPreviewShowing");
            isSheet=Hook.method(launcher,"isFolderSheetShow");
            getDragController=Hook.method(launcher,"getDragController");
            isDragging=Hook.method(cl.loadClass(P+"launcher.DragController"),"isDragging");
            getDragLayer=Hook.method(launcher,"getDragLayer");
            beingResized=Hook.method(drag,"isWidgetBeingResized");
            folderEditor=Hook.method(cl.loadClass(P+"launcher.shortcuts.SystemShortcutMenuItem"),"showFolderSheet",cl.loadClass(P+"temp_business_api.ILauncher"),folderModel);
            widgetEditor=Hook.method(drag,"addResizeFrame",item,widget,cell);
            folderInfo=Hook.method(folder,"getItemInfo");
            widgetInfo=Hook.method(widget,"getItemInfo");
            providerInfo=Hook.method(widget,"getAppWidgetInfo");
            spanX=Hook.field(item,"spanX");spanY=Hook.field(item,"spanY");container=Hook.field(item,"container");
            ready=true;
        }catch(Throwable e){Log.w(Hook.TAG,"native editor unavailable",e);}
    }

    boolean request(Context c,int mode){
        if(!ready||mode!=FOLDERS&&mode!=WIDGETS)return false;
        int id=++generation;
        awaitHome(c,mode,id,SystemClock.uptimeMillis()+10000);
        return true;
    }
    private void awaitHome(Context c,int mode,int id,long end){
        main.postDelayed(()->{
            if(id!=generation)return;
            try{
                Object launcher=getLauncher.invoke(null);
                if(launcher instanceof Activity&&safe((Activity)launcher)){
                    ViewGroup page=page((Activity)launcher);
                    if(page!=null){choose((Activity)launcher,page,mode,id);return;}
                }
            }catch(Throwable e){Log.w(Hook.TAG,"native editor request skipped",e);return;}
            if(SystemClock.uptimeMillis()<end)awaitHome(c,mode,id,end);
            else Toast.makeText(c,"Откройте обычную страницу рабочего стола и повторите.",Toast.LENGTH_LONG).show();
        },300);
    }

    private boolean safe(Activity a)throws Exception {
        if(a.isDestroyed()||a.isFinishing()||!a.hasWindowFocus())return false;
        if(!Boolean.TRUE.equals(isNormal.invoke(a,normal.get(null))))return false;
        if(Boolean.TRUE.equals(isDragAnim.invoke(a))||Boolean.TRUE.equals(isFolder.invoke(a))||
            Boolean.TRUE.equals(isEditing.invoke(a))||Boolean.TRUE.equals(isPreview.invoke(a))||Boolean.TRUE.equals(isSheet.invoke(a)))return false;
        Object drag=getDragController.invoke(a),layer=getDragLayer.invoke(a),space=getWorkspace.invoke(a);
        return drag!=null&&layer!=null&&space!=null&&!Boolean.TRUE.equals(isDragging.invoke(drag))&&
            !Boolean.TRUE.equals(beingResized.invoke(layer))&&Boolean.TRUE.equals(notScrolling.invoke(space));
    }
    private ViewGroup page(Activity a)throws Exception{
        Object p=currentLayout.invoke(getWorkspace.invoke(a));
        return p instanceof ViewGroup&&cell.isInstance(p)&&((ViewGroup)p).isAttachedToWindow()&&((ViewGroup)p).isShown()?(ViewGroup)p:null;
    }

    private static boolean inside(View v,ViewGroup p){
        if(v==null||!v.isAttachedToWindow()||!v.isShown()||v.getWidth()<=0||v.getHeight()<=0)return false;
        ViewParent q=v.getParent();
        while(q!=null){
            if(q==p){Rect r=new Rect();return v.getGlobalVisibleRect(r)&&r.width()>0&&r.height()>0;}
            q=q.getParent();
        }
        return false;
    }

    private void collect(ViewGroup g,ViewGroup page,int mode,ArrayList<View> views,int depth){
        if(depth>4||views.size()>=60)return;
        for(int i=0;i<g.getChildCount();i++){
            View v=g.getChildAt(i);
            if(mode==FOLDERS&&folder.isInstance(v)||mode==WIDGETS&&widget.isInstance(v)){
                if(inside(v,page))views.add(v);
            }else if(v instanceof ViewGroup)collect((ViewGroup)v,page,mode,views,depth+1);
        }
    }

    private Object info(View v,int mode)throws Exception{
        Object i=(mode==FOLDERS?folderInfo:widgetInfo).invoke(v);
        return i!=null&&container.getLong(i)==-100?i:null;
    }
    private AppWidgetProviderInfo provider(View v)throws Exception{
        Object i=providerInfo.invoke(v);
        if(!(i instanceof AppWidgetProviderInfo))return null;
        AppWidgetProviderInfo p=(AppWidgetProviderInfo)i;
        return p.provider!=null&&(p.resizeMode&3)!=0?p:null;
    }

    private String label(View v,Object info,int mode,Activity a,int index)throws Exception{
        String name=null;
        if(mode==FOLDERS)try{
            Object title=info.getClass().getMethod("getTitle",Context.class).invoke(info,a);
            if(title!=null)name=title.toString();
        }catch(Throwable ignored){}
        else{
            AppWidgetProviderInfo p=provider(v);
            if(p!=null)try{name=p.loadLabel(a.getPackageManager());}catch(Throwable ignored){}
        }
        if(name==null||name.trim().isEmpty())name=(mode==FOLDERS?"Папка ":"Виджет ")+index;
        return name+" — "+spanX.getInt(info)+"×"+spanY.getInt(info);
    }

    private void choose(Activity a,ViewGroup page,int mode,int id)throws Exception{
        ArrayList<View> views=new ArrayList<>(),eligible=new ArrayList<>();
        ArrayList<Object> infos=new ArrayList<>();
        ArrayList<String> names=new ArrayList<>();
        collect(page,page,mode,views,0);
        for(View v:views){
            try{
                Object i=info(v,mode);if(i==null)continue;
                if(mode==FOLDERS&&!folderModel.isInstance(i)||mode==WIDGETS&&provider(v)==null)continue;
                eligible.add(v);infos.add(i);names.add(label(v,i,mode,a,names.size()+1));
            }catch(Throwable ignored){}
        }
        if(names.isEmpty()){
            new AlertDialog.Builder(a).setTitle("Нечего изменять на этой странице").setMessage(mode==FOLDERS?
                "Перейдите на страницу с папкой и снова откройте управление.":
                "Здесь нет стандартных Android-виджетов с разрешённым изменением размеров. Некоторые виджеты MIUI/MAML имеют фиксированную сетку — их нельзя безопасно растянуть.").setPositiveButton("Понятно",null).show();
            return;
        }
        new AlertDialog.Builder(a)
            .setTitle(mode==FOLDERS?"Папка · 2×2 может занять другое место":"Виджет · штатные ручки размера")
            .setItems(names.toArray(new String[0]),(d,n)->{
                if(id!=generation)return;
                View v=eligible.get(n);Object item=infos.get(n);
                open(a,page,v,item,mode,id,SystemClock.uptimeMillis()+2000);
            }).setNegativeButton("Отмена",null).show();
    }

    private void open(Activity a,ViewGroup page,View v,Object oldItem,int mode,int id,long end){
        main.postDelayed(()->{
            if(id!=generation)return;
            try{
                if(safe(a)&&page(a)==page&&inside(v,page)&&info(v,mode)==oldItem){
                    // User chooses actual new grid size inside MiuiHome. No custom model writes.
                    if(mode==FOLDERS&&folderModel.isInstance(oldItem))folderEditor.invoke(null,a,oldItem);
                    else if(mode==WIDGETS&&provider(v)!=null)widgetEditor.invoke(getDragLayer.invoke(a),oldItem,v,page);
                    else return;
                    generation++;
                    Log.i(Hook.TAG,"opened stock "+(mode==FOLDERS?"folder":"widget")+" size editor");
                    return;
                }
            }catch(Throwable e){Log.w(Hook.TAG,"stock editor skipped",e);return;}
            if(SystemClock.uptimeMillis()<end)open(a,page,v,oldItem,mode,id,end);
            else Toast.makeText(a,"Страница или элемент поменялись. Повторите выбор.",Toast.LENGTH_LONG).show();
        },180);
    }
}
