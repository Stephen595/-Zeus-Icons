package local.zeus.icons;
import android.os.Looper;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Matrix;
import android.graphics.Point;
import android.text.Layout;
import android.util.Log;
import android.view.*;
import android.widget.*;
import java.lang.ref.WeakReference;
import java.util.*;
import de.robv.android.xposed.*;
/** Narrow instance hooks only, never touches widget providers/RemoteViews, host IDs or launcher DB. */
final class CellDecor {
    private static final String P="com.miui.home.";
    private static final int FOLDER=1, WRAPPED=2, STANDARD=3;
    private static final class State {
        final int kind; State(int k){kind=k;}
        WeakReference<View> target=new WeakReference<>(null),title=new WeakReference<>(null);
        float s=1,x,y,ty; boolean owned; int actual=-1;
        boolean cropOwned,cropApplied,cropPending;Rect originalClip,visibleClip;
        WidgetPin.Key pin;WeakReference<ViewGroup> pinPage=new WeakReference<>(null);
        final ArrayList<WeakReference<ViewGroup>> openClips=new ArrayList<>();
        WeakReference<ViewTreeObserver> observer=new WeakReference<>(null);
        ViewTreeObserver.OnWindowFocusChangeListener focusListener;
    }
    private final WeakHashMap<ViewGroup,State> cells=new WeakHashMap<>();
    private final Live live;
    private Class<?> wrapper,workspace,cellLayout;
    private static final class ClipState{final boolean children,padding;boolean changedChildren,changedPadding;final WeakHashMap<ViewGroup,Boolean> owners=new WeakHashMap<>();ClipState(ViewGroup v){children=v.getClipChildren();padding=v.getClipToPadding();}}
    private final WeakHashMap<ViewGroup,ClipState> clips=new WeakHashMap<>();
    private boolean freeFolder,freeWidget,cropWidget;
    private final Handler main=new Handler(Looper.getMainLooper());
    private boolean refreshPending;
    private int refreshStep;
    private Bundle lastReport;private long measuredAt;private boolean capturePending;
    private int folder=100,widget=100,logs=0,presentedLogs=0,skipLogs=0;
    CellDecor(Live l){live=l;}
    void change(int f,int w,boolean ff,boolean fw,boolean crop){
        boolean changedFolder=freeFolder!=ff,changedWidget=freeWidget!=fw||cropWidget!=crop;freeFolder=ff;freeWidget=fw;cropWidget=crop;
        folder=CellFit.pct(f);widget=CellFit.pct(w);logs=0;presentedLogs=0;skipLogs=0;
        for(ViewGroup g:new ArrayList<>(cells.keySet()))if(g!=null)try{State s=cells.get(g);if(s!=null&&(s.kind==FOLDER?changedFolder:changedWidget))restore(s,g);apply(g);}catch(Throwable e){Log.w(Hook.TAG,"cell refresh skipped",e);}
        sweepClips();
        if(freeFolder||freeWidget)requestRefresh();
    }
    void install(ClassLoader cl){
        try {
            workspace=cl.loadClass(P+"launcher.Workspace");
            cellLayout=cl.loadClass(P+"launcher.CellLayout");
            wrapper=cl.loadClass(P+"launcher.widget.LauncherAppWidgetHostViewContainer");
            watch(cl.loadClass(P+"folder.FolderIcon"),FOLDER);
            watch(wrapper,WRAPPED);
            watch(cl.loadClass(P+"launcher.LauncherAppWidgetHostView"),STANDARD);
            Log.i(Hook.TAG,"folder/widget sizing ready");
        }catch(Throwable e){Log.w(Hook.TAG,"folder/widget sizing unavailable",e);}
    }
    private void watch(Class<?> cls,int kind){
        XposedBridge.hookAllConstructors(cls,new XC_MethodHook(){
            protected void afterHookedMethod(MethodHookParam p){
                if(p.hasThrowable()||Looper.myLooper()!=Looper.getMainLooper()||!(p.thisObject instanceof ViewGroup))return;
                ViewGroup g=(ViewGroup)p.thisObject;
                if(cells.containsKey(g))return;
                cells.put(g,new State(kind));
                g.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{try{apply((ViewGroup)v);}catch(Throwable e){Log.w(Hook.TAG,"cell layout skipped",e);}});
                g.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View v){State s=cells.get(g);if(s!=null)attachFocus(s,g);}public void onViewDetachedFromWindow(View v){State s=cells.get(g);if(s!=null){removeFocus(s);restore(s,g);}}});
                if(g.isAttachedToWindow())attachFocus(cells.get(g),g);
            }
        });
    }
    // Each attach registers one listener; all same-window callbacks coalesce into one scan.
    private void attachFocus(State s,ViewGroup g){
        if(s==null)return;ViewTreeObserver o=g.getViewTreeObserver();
        if(s.observer.get()==o&&s.focusListener!=null)return;
        removeFocus(s);
        if(o==null||!o.isAlive())return;
        s.focusListener=hasFocus->{if(hasFocus&&(freeFolder||freeWidget))requestRefresh();};
        o.addOnWindowFocusChangeListener(s.focusListener);s.observer=new WeakReference<>(o);
    }
    private void removeFocus(State s){
        ViewTreeObserver o=s.observer.get();
        if(o!=null&&o.isAlive()&&s.focusListener!=null)o.removeOnWindowFocusChangeListener(s.focusListener);
        s.focusListener=null;s.observer=new WeakReference<>(null);
    }
    private void requestRefresh(){
        if(refreshPending)return;refreshPending=true;refreshStep=0;
        refreshPass();
    }
    private void refreshPass(){
        // Some MiuiHome pages remain scaled through the return animation. Only a short bounded
        // series after Apply/focus, coalesced across all cells; no perpetual frame hooks.
        final int[] delays={80,160,300,520,800};
        main.postDelayed(()->{
            if(!freeFolder&&!freeWidget){refreshPending=false;return;}
            for(ViewGroup g:new ArrayList<>(cells.keySet()))if(g!=null&&g.hasWindowFocus())try{
                State s=cells.get(g);if(s!=null&&(s.kind==FOLDER?freeFolder:freeWidget))apply(g);
            }catch(Throwable e){Log.w(Hook.TAG,"focus resize skipped",e);}
            sweepClips();
            if(++refreshStep<delays.length)refreshPass();else refreshPending=false;
        },delays[refreshStep]);
    }
    private static boolean eq(float a,float b){return Math.abs(a-b)<0.001f;}
    private void restore(State s,ViewGroup g){
        releaseClips(s,g);s.actual=-1;s.cropApplied=false;s.cropPending=false;s.pin=null;s.pinPage=new WeakReference<>(null);
        View v=s.target.get(),title=s.title.get();
        restoreOwnClip(s,v);
        if(s.owned&&v!=null){
            if(eq(v.getScaleX(),s.s))v.setScaleX(1);
            if(eq(v.getScaleY(),s.s))v.setScaleY(1);
            if(eq(v.getTranslationX(),s.x))v.setTranslationX(0);
            if(eq(v.getTranslationY(),s.y))v.setTranslationY(0);
        }
        if(s.owned&&title!=null&&eq(title.getTranslationY(),s.ty))title.setTranslationY(0);
        s.s=1;s.x=s.y=s.ty=0;s.owned=false;
    }
    private void restoreOwnClip(State s,View v){
        if(s.cropOwned&&v!=null){
            Rect now=v.getClipBounds();
            if(Objects.equals(now,s.visibleClip))v.setClipBounds(s.originalClip);
        }
        s.cropOwned=false;s.visibleClip=null;s.originalClip=null;
    }
    private boolean clipSafe(State s,View v){
        Rect clip=v.getClipBounds();
        if(s.cropOwned){
            if(Objects.equals(clip,s.visibleClip))return clipTreeSafe(v,0,new int[]{384});
            s.cropOwned=false;s.visibleClip=null;s.originalClip=null;
        }
        // Never replace an unrelated partial clipping mask.
        if(clip!=null&&!clip.equals(new Rect(0,0,v.getWidth(),v.getHeight())))return false;
        int[] budget={384};
        return clipTreeSafe(v,0,budget);
    }
    private static boolean clipTreeSafe(View v,int depth,int[] budget){
        if(--budget[0]<0||depth>12||v instanceof SurfaceView)return false;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++)if(!clipTreeSafe(g.getChildAt(i),depth+1,budget))return false;
        }
        return true;
    }
    private void setOwnClip(State s,View v,Rect clip){
        if(!s.cropOwned){Rect old=v.getClipBounds();s.originalClip=old!=null?new Rect(old):null;s.cropOwned=true;}
        if(!Objects.equals(v.getClipBounds(),clip))v.setClipBounds(clip);
        s.visibleClip=new Rect(clip);
    }
    private CellPresented presented(ViewGroup g,State s){
        if(g==null)return null;
        View target=s.target.get();
        if(target==null||target.getParent()!=g){
            target=s.kind==FOLDER?find(g,"icon_container"):s.kind==WRAPPED?find(g,"widget_container"):g.getChildCount()==1?g.getChildAt(0):null;
        }
        try{return CellPresented.sample(g,target,s.kind==FOLDER);}catch(Throwable e){if(presentedLogs++<6)Log.w(Hook.TAG,"geometry readback unavailable",e);return null;}
    }
    private Bundle reportNow(){
        Bundle b=new Bundle();
        int[] min={Integer.MAX_VALUE,Integer.MAX_VALUE},max={0,0},count={0,0};
        int[] visibleWidthMin={Integer.MAX_VALUE,Integer.MAX_VALUE},visibleWidthMax={0,0},visibleHeightMin={Integer.MAX_VALUE,Integer.MAX_VALUE},visibleHeightMax={0,0};
        Rect r=new Rect();int cropCount=0,cropPending=0;
        for(Map.Entry<ViewGroup,State> e:cells.entrySet()){ 
            ViewGroup g=e.getKey();State s=e.getValue();
            if(g==null||!g.hasWindowFocus()||!g.isShown()||!g.getGlobalVisibleRect(r)||
                r.width()<1||r.height()<1||(long)r.width()*r.height()*4<(long)g.getWidth()*g.getHeight()*3)continue;
            CellPresented now=presented(g,s);if(now==null)continue;
            if(s.cropApplied)cropCount++;if(s.cropPending)cropPending++;
            int k=s.kind==FOLDER?0:1,measured=Math.min(now.scaleX,now.scaleY);
            min[k]=Math.min(min[k],measured);max[k]=Math.max(max[k],measured);count[k]++;
            visibleWidthMin[k]=Math.min(visibleWidthMin[k],now.visibleX);visibleWidthMax[k]=Math.max(visibleWidthMax[k],now.visibleX);
            visibleHeightMin[k]=Math.min(visibleHeightMin[k],now.visibleY);visibleHeightMax[k]=Math.max(visibleHeightMax[k],now.visibleY);
            if(presentedLogs++<40)Log.i(Hook.TAG,"cell geometry "+(k==0?"folder":"widget")+" host="+g.getClass().getSimpleName()+
                " request="+(k==0?folder:widget)+"% planned="+s.actual+"% actual="+now.scaleX+"x"+now.scaleY+
                "% native="+now.baseW+"x"+now.baseH+" visible="+now.visibleW+"x"+now.visibleH+" ("+now.visibleX+"x"+now.visibleY+
                "%) content="+now.probeClass+" "+now.probeW+"x"+now.probeH+" anchorDelta="+(Math.round(now.anchorX*100)/100f)+","+(Math.round(now.anchorY*100)/100f)+"px");
        }
        for(int k=0;k<2;k++){String t=k==0?"folder":"widget";b.putInt(t+"Count",count[k]);b.putInt(t+"Min",count[k]>0?min[k]:-1);b.putInt(t+"Max",count[k]>0?max[k]:-1);b.putInt(t+"VisibleWidthMin",count[k]>0?visibleWidthMin[k]:-1);b.putInt(t+"VisibleWidthMax",count[k]>0?visibleWidthMax[k]:-1);b.putInt(t+"VisibleHeightMin",count[k]>0?visibleHeightMin[k]:-1);b.putInt(t+"VisibleHeightMax",count[k]>0?visibleHeightMax[k]:-1);}
        b.putInt("widgetCropCount",cropCount);b.putInt("widgetCropPending",cropPending);
        b.putInt("folderMeasuredRequest",folder);b.putInt("widgetMeasuredRequest",widget);
        b.putBoolean("folderMeasuredFree",freeFolder);b.putBoolean("widgetMeasuredFree",freeWidget);b.putBoolean("widgetMeasuredCrop",cropWidget);
        return b;
    }
    private void captureMeasurement(){
        if(capturePending)return;capturePending=true;
        main.postDelayed(()->{capturePending=false;Bundle b=reportNow();
            if(b.getInt("folderCount")+b.getInt("widgetCount")>0){lastReport=b;measuredAt=SystemClock.uptimeMillis();}
        },140);
    }
    Bundle report(){
        Bundle now=reportNow();boolean fresh=now.getInt("folderCount")+now.getInt("widgetCount")>0;
        if(fresh){lastReport=now;measuredAt=SystemClock.uptimeMillis();}
        else if(lastReport!=null)now=new Bundle(lastReport);
        now.putBoolean("lastMeasured",!fresh);
        now.putBoolean("settingsChangedSinceMeasurement",now.getInt("folderMeasuredRequest",-1)!=folder||now.getInt("widgetMeasuredRequest",-1)!=widget||
            now.getBoolean("folderMeasuredFree")!=freeFolder||now.getBoolean("widgetMeasuredFree")!=freeWidget||now.getBoolean("widgetMeasuredCrop")!=cropWidget);
        if(measuredAt>0)now.putLong("measuredAgoMs",Math.max(0,SystemClock.uptimeMillis()-measuredAt));
        return now;
    }
    private boolean hasVisibleHomeMeasurement(){
        Rect r=new Rect();
        for(Map.Entry<ViewGroup,State> e:cells.entrySet()){
            ViewGroup g=e.getKey();if(g!=null&&e.getValue().actual>=0&&g.hasWindowFocus()&&g.isShown()&&g.getGlobalVisibleRect(r)&&r.width()>0&&r.height()>0&&
                (long)r.width()*r.height()*4>=(long)g.getWidth()*g.getHeight()*3)return true;
        }
        return false;
    }
    private static Rect pageBounds(ViewGroup g,ViewGroup page){
        // Logical layout coordinates must not depend on the temporary clip/scale of Workspace
        // while it moves across pages or plays the app-to-home spring. Visual geometry
        // stays within the page's actual layout rectangle.
        View v=g;int x=0,y=0;
        while(v!=null&&v!=page){
            if(!eq(v.getScaleX(),1)||!eq(v.getScaleY(),1)||!eq(v.getRotation(),0)||!eq(v.getRotationX(),0)||!eq(v.getRotationY(),0))return null;
            ViewParent parent=v.getParent();if(!(parent instanceof View))return null;
            View p=(View)parent;x+=v.getLeft()-p.getScrollX();y+=v.getTop()-p.getScrollY();v=p;
        }
        if(v!=page||!eq(page.getScaleX(),1)||!eq(page.getScaleY(),1)||!eq(page.getRotation(),0)||
            !eq(page.getRotationX(),0)||!eq(page.getRotationY(),0)||page.getWidth()<=0||page.getHeight()<=0)return null;
        Rect pr=new Rect(page.getPaddingLeft()-x,page.getPaddingTop()-y,
                page.getWidth()-page.getPaddingRight()-x,page.getHeight()-page.getPaddingBottom()-y);
        return pr.width()>0&&pr.height()>0?pr:null;
    }
    private void ensureClips(State s,ViewGroup g,ViewGroup page){
        ArrayList<ViewGroup> chain=new ArrayList<>();View v=g;
        while(v instanceof ViewGroup){chain.add((ViewGroup)v);if(v==page)break;v=v.getParent() instanceof View?(View)v.getParent():null;}
        if(v!=page)return;
        boolean same=s.openClips.size()==chain.size();
        if(same)for(int i=0;i<chain.size();i++)if(s.openClips.get(i).get()!=chain.get(i)){same=false;break;}
        if(same){
            // Some launcher redraws independently re-enable a group's clip flag. We only own the
            // same previously verified chain, and the original values are still recorded.
            for(ViewGroup host:chain){ClipState c=clips.get(host);if(c!=null){if(host.getClipChildren()){host.setClipChildren(false);c.changedChildren=true;}if(host!=page&&host.getClipToPadding()){host.setClipToPadding(false);c.changedPadding=true;}}}
            return;
        }
        releaseClips(s,g);
        for(ViewGroup host:chain){
            ClipState c=clips.get(host);if(c==null){c=new ClipState(host);clips.put(host,c);}
            c.owners.put(g,Boolean.TRUE);
            if(host.getClipChildren()){host.setClipChildren(false);c.changedChildren=true;}
            if(host!=page&&host.getClipToPadding()){host.setClipToPadding(false);c.changedPadding=true;}
            s.openClips.add(new WeakReference<>(host));
        }
    }
    private void releaseClips(State s,ViewGroup g){
        for(WeakReference<ViewGroup> ref:s.openClips){ViewGroup host=ref.get();if(host==null)continue;ClipState c=clips.get(host);if(c!=null)c.owners.remove(g);}
        s.openClips.clear();sweepClips();
    }
    private void sweepClips(){
        for(ViewGroup host:new ArrayList<>(clips.keySet())){
            if(host==null)continue;ClipState c=clips.get(host);
            if(c!=null&&c.owners.isEmpty()){
                // Only undo the disabled flags we could have changed, after the last owner releases them.
                if(c.changedChildren&&!host.getClipChildren()&&c.children)host.setClipChildren(true);
                if(c.changedPadding&&!host.getClipToPadding()&&c.padding)host.setClipToPadding(true);
                clips.remove(host);
            }
        }
    }
    private WidgetPin.Key pinKey(int pct,ViewGroup g,ViewGroup page,View v){
        State owner=cells.get(g);boolean crop=owner!=null&&owner.kind!=FOLDER&&cropWidget;
        return new WidgetPin.Key(pct,crop,g.getWidth(),g.getHeight(),g.getLeft(),g.getTop(),
            v.getLeft(),v.getTop(),v.getWidth(),v.getHeight(),page.getWidth(),page.getHeight());
    }
    private boolean holdFreeCell(State s,ViewGroup g,ViewGroup page,View v,int pct){
        if(!s.owned||s.target.get()!=v||s.pinPage.get()!=page||s.pin==null||!s.pin.same(pinKey(pct,g,page,v)))return false;
        View title=s.title.get();
        if(!OwnedTransform.accept(v.getScaleX(),s.s,1)||!OwnedTransform.accept(v.getScaleY(),s.s,1)||
           !OwnedTransform.accept(v.getTranslationX(),s.x,0)||!OwnedTransform.accept(v.getTranslationY(),s.y,0)||
           !eq(v.getRotation(),0)||!eq(v.getRotationX(),0)||!eq(v.getRotationY(),0)||
           title!=null&&!OwnedTransform.accept(title.getTranslationY(),s.ty,0))return false;
        if(s.cropOwned&&s.visibleClip!=null&&!Objects.equals(v.getClipBounds(),s.visibleClip)){
            if(!Objects.equals(v.getClipBounds(),s.originalClip)||!clipTreeSafe(v,0,new int[]{384}))return false;
            v.setClipBounds(s.visibleClip);
        }
        if(!eq(v.getScaleX(),s.s))v.setScaleX(s.s);if(!eq(v.getScaleY(),s.s))v.setScaleY(s.s);
        if(!eq(v.getTranslationX(),s.x))v.setTranslationX(s.x);if(!eq(v.getTranslationY(),s.y))v.setTranslationY(s.y);
        if(title!=null&&title.isAttachedToWindow()&&!eq(title.getTranslationY(),s.ty))title.setTranslationY(s.ty);
        s.actual=Math.round(s.s*100);s.cropApplied=s.cropOwned;
        if(logs++<30)Log.i(Hook.TAG,(s.kind==FOLDER?"folder":"widget")+" anchor held scale="+s.actual+"% dx="+s.x+" dy="+s.y);
        return true;
    }
    View ownedFolderTarget(View root){
        if(!(root instanceof ViewGroup))return null;
        State s=cells.get((ViewGroup)root);
        if(s==null||s.kind!=FOLDER||!s.owned||Math.abs(s.s-1)<.01f)return null;
        View target=s.target.get();
        if(target==null||target.getParent()!=root||!target.isAttachedToWindow()||
           !eq(target.getScaleX(),s.s)||!eq(target.getScaleY(),s.s))return null;
        return target;
    }
    // Predicted native desktop miniature for a currently module-owned folder, including
    // its retained content pose even if stock has briefly restored an individual property.
    // No bitmap, label, package or other item data is read.
    RectF folderPreviewExpected(View root,View preview){
        if(!(root instanceof ViewGroup)||preview==null||!root.isAttachedToWindow()||!preview.isAttachedToWindow()||preview.getWidth()<4||preview.getHeight()<4)return null;
        State s=cells.get((ViewGroup)root);if(s==null||s.kind!=FOLDER||!s.owned||Math.abs(s.s-1)<.008f)return null;
        View content=s.target.get();if(content==null||content.getParent()!=root||!content.isAttachedToWindow()||content.getWidth()<4||content.getHeight()<4)return null;
        if(!OwnedTransform.accept(content.getScaleX(),s.s,1)||!OwnedTransform.accept(content.getScaleY(),s.s,1)||
           !OwnedTransform.accept(content.getTranslationX(),s.x,0)||!OwnedTransform.accept(content.getTranslationY(),s.y,0)||
           !eq(content.getRotation(),0)||!eq(content.getRotationX(),0)||!eq(content.getRotationY(),0))return null;
        View v=preview;for(int i=0;v!=null&&v!=content&&i<24;i++){ViewParent p=v.getParent();v=p instanceof View?(View)p:null;}if(v!=content)return null;
        Matrix actual=new Matrix(),target=new Matrix(),inverse=new Matrix(),relative=new Matrix(),base=new Matrix();
        preview.transformMatrixToGlobal(actual);content.transformMatrixToGlobal(target);if(!target.invert(inverse))return null;
        relative.setConcat(inverse,actual);root.transformMatrixToGlobal(base);
        Matrix desired=new Matrix();desired.setScale(s.s,s.s,content.getPivotX(),content.getPivotY());
        desired.postTranslate(content.getLeft()-root.getScrollX()+s.x,content.getTop()-root.getScrollY()+s.y);
        Matrix expected=new Matrix(),global=new Matrix();expected.setConcat(base,desired);global.setConcat(expected,relative);
        float[] p=new float[9];global.getValues(p);if(!FolderCloseMath.axis(p[0],p[4],p[1],p[3]))return null;
        RectF r=new RectF(0,0,preview.getWidth(),preview.getHeight());global.mapRect(r);return r;
    }
    void refreshFolderHandoff(View root){
        if(!(root instanceof ViewGroup))return;
        State s=cells.get((ViewGroup)root);if(s!=null&&s.kind==FOLDER)try{apply((ViewGroup)root);}catch(Throwable e){Log.w(Hook.TAG,"folder close refresh skipped",e);}
    }
    // Native widget motion may only target a currently module-owned, scaled child.
    View ownedWidgetTarget(View root){
        if(!(root instanceof ViewGroup))return null;
        State s=cells.get((ViewGroup)root);
        if(s==null||s.kind==FOLDER||!s.owned||Math.abs(s.s-1)<.01f)return null;
        View target=s.target.get();
        if(target==null||target.getParent()!=root||!target.isAttachedToWindow()||
            !eq(target.getScaleX(),s.s)||!eq(target.getScaleY(),s.s))return null;
        return target;
    }
    private static View find(View v,String id){
        int n=v.getResources().getIdentifier(id,"id","com.miui.home");return n==0?null:v.findViewById(n);
    }
    private void apply(ViewGroup g){
        State st=cells.get(g);if(st==null)return;
        st.actual=-1;st.cropApplied=false;st.cropPending=false;
        if(!g.isAttachedToWindow()){restore(st,g);return;}
        if(g.getWidth()<=0||g.getHeight()<=0||g.getVisibility()!=View.VISIBLE)return;
        boolean inWorkspace=false;ViewGroup page=null;
        for(ViewParent p=g.getParent();p!=null;p=p.getParent()){
            if(st.kind==STANDARD&&wrapper.isInstance(p)){restore(st,g);return;}
            if(page==null&&cellLayout.isInstance(p)&&p instanceof ViewGroup)page=(ViewGroup)p;
            if(workspace.isInstance(p)){inWorkspace=true;break;}
        }
        if(!inWorkspace||page==null){restore(st,g);return;}
        live.track(g,0); // ensures preferences receiver also starts on a widget-only page
        int pct=st.kind==FOLDER?folder:widget;
        if(pct==100){if(st.owned)restore(st,g);st.actual=100;if(g.hasWindowFocus())captureMeasurement();return;}
        View v=st.kind==FOLDER?find(g,"icon_container"):st.kind==WRAPPED?find(g,"widget_container"):g.getChildCount()==1?g.getChildAt(0):null;
        if(v==null||v.getParent()!=g||v.getWidth()<=0||v.getHeight()<=0){restore(st,g);return;}
        if(v.getVisibility()!=View.VISIBLE){
            // Opening a folder temporarily hides its preview. That isn't a resize or rebind.
            if(st.kind==FOLDER&&st.target.get()==v&&st.owned&&v.isAttachedToWindow())return;
            restore(st,g);return;
        }
        boolean freeCellNow=(st.kind==FOLDER?freeFolder:freeWidget)&&pct>100;
        // Preserve the last owned local scale when the native page animates. V6.5 real logs
        // showed free 113 -> temporary bounded 101 -> free 113 during folder close.
        Rect stableCellBounds=freeCellNow?pageBounds(g,page):null;
        if(freeCellNow&&(!g.hasWindowFocus()||stableCellBounds==null)){
            if(holdFreeCell(st,g,page,v,pct))return;
            if(stableCellBounds==null)return; // wait for real layout, never flash bounded size
        }
        TextView text=null;
        if(st.kind!=STANDARD){View q=find(g,"icon_title");if(q instanceof TextView)text=(TextView)q;}
        View title=null;float titleY=-1,titleH=0;
        if(text!=null&&text.isShown()&&text.getText().length()>0&&text.getLayout()!=null){
            Layout l=text.getLayout();int n=l.getLineCount();
            if(n>0){
                int acc=0;View q=text;while(q!=null&&q!=g){acc+=q.getTop()-q.getScrollY();if(q.getParent()==g){title=q;break;}q=q.getParent() instanceof View?(View)q.getParent():null;}
                if(title!=null&&title!=v){
                    titleY=acc+text.getBaseline()-l.getLineBaseline(0)+l.getLineTop(0);
                    titleH=l.getLineBottom(n-1)-l.getLineTop(0);
                }else{title=null;}
            }
        }
        if(st.target.get()!=v||st.title.get()!=title){restore(st,g);st.target=new WeakReference<>(v);st.title=new WeakReference<>(title);}
        // MiuiHome can restore each property independently; a reset of only the scale
        // must not permanently stop future resizes. Accept previous-owned or identity
        // per property, but never overwrite an in-flight foreign animation.
        boolean safe=OwnedTransform.accept(v.getScaleX(),st.s,1)&&OwnedTransform.accept(v.getScaleY(),st.s,1)&&
            OwnedTransform.accept(v.getTranslationX(),st.x,0)&&OwnedTransform.accept(v.getTranslationY(),st.y,0)&&
            eq(v.getRotation(),0)&&eq(v.getRotationX(),0)&&eq(v.getRotationY(),0)&&
            (title==null||OwnedTransform.accept(title.getTranslationY(),st.ty,0));
        if(!safe){
            if(st.kind==FOLDER&&skipLogs++<12)Log.i(Hook.TAG,"folder deferred native sx="+v.getScaleX()+" sy="+v.getScaleY()+
                " tx="+v.getTranslationX()+" ty="+v.getTranslationY()+" titleY="+(title==null?0:title.getTranslationY())+
                " owned="+st.s+","+st.x+","+st.y+","+st.ty);
            return;
        }
        float gap=2*g.getResources().getDisplayMetrics().density;
        if(titleH>0){
            // Native FontMetrics/line bottom may extend a few pixels past the cell,
            // even though the glyphs themselves fit (observed 506+48 inside 550).
            // Reserve the ordinary gap and normalise only the tiny native overhang.
            float[] label=LabelBounds.fit(titleY,titleH,g.getHeight(),gap);
            if(label==null){
                if(st.kind==FOLDER&&skipLogs++<12)Log.i(Hook.TAG,"folder title geometry unavailable: "+titleY+"+"+titleH+" of "+g.getHeight());
                restore(st,g);return;
            }
            titleY=label[0];titleH=label[1];
        }
        boolean free=(st.kind==FOLDER?freeFolder:freeWidget)&&pct>100;
        // Never show oversized content outside the desktop page and never intercept events beyond its original cell.
        Rect bounds=null;
        if(free)bounds=stableCellBounds;
        if(bounds!=null)ensureClips(st,g,page);else releaseClips(st,g);
        CellFit.Result r=bounds!=null?FreeCellFit.fit(pct,v.getLeft(),v.getTop(),v.getWidth(),v.getHeight(),
            v.getPivotX(),v.getPivotY(),titleY,titleH,gap,bounds.left,bounds.top,bounds.right,bounds.bottom):
            CellFit.fit(pct,g.getWidth(),g.getHeight(),v.getLeft(),v.getTop(),v.getWidth(),v.getHeight(),v.getPivotX(),v.getPivotY(),titleY,titleH,gap);
        // Widget-specific anchor: never shift the original centre to make enlargement fit.
        // Uncropped modes cap symmetric expansion instead. Folders retain their existing math.
        if(st.kind!=FOLDER)r=WidgetCover.fitCentered(pct,v.getLeft(),v.getTop(),v.getWidth(),v.getHeight(),
            v.getPivotX(),v.getPivotY(),titleY,titleH,gap,bounds!=null?bounds.left:0,bounds!=null?bounds.top:0,
            bounds!=null?bounds.right:g.getWidth(),bounds!=null?bounds.bottom:g.getHeight());
        // Every free widget keeps its requested scale and anchor. Only actual page overflow
        // is removed; an explicit crop selection uses the same physical viewport boundary.
        boolean cover=free&&st.kind!=FOLDER;
        Rect crop=null;
        if(cover){
            if(bounds!=null){
                WidgetCover.Result wr=WidgetCover.fit(pct,v.getLeft(),v.getTop(),v.getWidth(),v.getHeight(),v.getPivotX(),v.getPivotY(),titleY,titleH,gap,bounds.left,bounds.top,bounds.right,bounds.bottom);
                if(!wr.cropped)r=wr.visual;
                else if(clipSafe(st,v)){crop=new Rect(wr.clipLeft,wr.clipTop,wr.clipRight,wr.clipBottom);r=wr.visual;st.cropApplied=true;}
                else st.cropPending=true; // restrictive native clip/SurfaceView: bounded centered fallback
            }else st.cropPending=true;
        }
        if(crop!=null)setOwnClip(st,v,crop);else restoreOwnClip(st,v);
        st.actual=Math.round(r.scale*100);
        if(!eq(v.getScaleX(),r.scale))v.setScaleX(r.scale);if(!eq(v.getScaleY(),r.scale))v.setScaleY(r.scale);
        if(!eq(v.getTranslationX(),r.dx))v.setTranslationX(r.dx);if(!eq(v.getTranslationY(),r.dy))v.setTranslationY(r.dy);
        if(title!=null&&!eq(title.getTranslationY(),r.titleDy))title.setTranslationY(r.titleDy);
        if(!st.owned&&logs++<14)Log.i(Hook.TAG,(st.kind==FOLDER?"folder":"widget")+" cell "+g.getWidth()+"x"+g.getHeight()+" content "+v.getWidth()+"x"+v.getHeight()+" request="+pct+"% applied="+Math.round(100*r.scale)+"%");
        st.owned=true;st.s=r.scale;st.x=r.dx;st.y=r.dy;st.ty=r.titleDy;
        if(freeCellNow&&bounds!=null){st.pin=pinKey(pct,g,page,v);st.pinPage=new WeakReference<>(page);}else{st.pin=null;st.pinPage=new WeakReference<>(null);}if(g.hasWindowFocus())captureMeasurement();
        if(st.kind!=FOLDER&&logs<30){
            float deltaX=r.dx+(v.getPivotX()-v.getWidth()*.5f)*(1-r.scale),deltaY=r.dy+(v.getPivotY()-v.getHeight()*.5f)*(1-r.scale);
            Log.i(Hook.TAG,"widget anchor delta="+deltaX+","+deltaY+" px scale="+st.actual+"%");
        }
        if(logs++<30)Log.i(Hook.TAG,("cell size "+(st.kind==FOLDER?"folder":"widget")+" host="+g.getClass().getSimpleName()+" request="+pct+"% applied="+st.actual+"% mode="+(st.cropApplied?"crop":bounds!=null?"free":"fit")+(bounds!=null?" page="+bounds.width()+"x"+bounds.height():"")+(st.cropApplied?" visible="+Math.round(crop.width()*r.scale)+"x"+Math.round(crop.height()*r.scale):"")+(st.cropPending?" crop-pending":"")));
    }
}