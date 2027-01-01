package local.zeus.icons;

import android.content.*;
import android.content.pm.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.util.*;

final class Pack {
    static final String KEY="pack";
    static final String[] ACTIONS={"org.adw.launcher.THEMES","com.novalauncher.THEME",
        "com.gau.go.launcherex.theme","com.dlto.atom.launcher.THEME","net.oneplus.launcher.icons",
        "com.anddoes.launcher.THEME","com.teslacoilsw.launcher.THEME","com.fede.launcher.THEME_ICONPACK",
        "com.tsf.shell.themes","com.actionlauncher.THEME","com.ss.launcher2.THEME"};
    final TreeSet<String> art=new TreeSet<>();
    final String pkg;
    final Resources res;
    final HashMap<String,String> exact=new HashMap<>(),fallback=new HashMap<>();
    static String label(Context ctx,String pkg){
        if(pkg.isEmpty())return "Значки MiuiHome";
        try{PackageManager pm=ctx.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();
        }catch(Exception e){return pkg;}
    }
    static List<String> find(Context c){
        PackageManager pm=c.getPackageManager();
        Set<String> packs=new LinkedHashSet<>();
        for(String action:ACTIONS)
            for(ResolveInfo ri:pm.queryIntentActivities(new Intent(action),0))packs.add(ri.activityInfo.packageName);
        for(ResolveInfo ri:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory("com.teslacoilsw.launcher.THEME"),0))
            packs.add(ri.activityInfo.packageName);
        for(ResolveInfo ri:apps(pm)){
            String p=ri.activityInfo.packageName;
            if(packs.contains(p))continue;
            try{
                Resources r=pm.getResourcesForApplication(p);
                if(r.getIdentifier("appfilter","xml",p)!=0)packs.add(p);
                else if(p.contains("icon")||p.contains("theme")){
                    try(InputStream ignored=r.getAssets().open("appfilter.xml")){packs.add(p);}
                }
            }catch(Exception ignored){}
        }
        List<String> result=new ArrayList<>(packs);
        result.sort((a,b)->label(c,a).compareToIgnoreCase(label(c,b)));
        return result;
    }
    static List<ResolveInfo> apps(PackageManager pm){
        return pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
    }
    Pack(Context context,String name)throws Exception{
        pkg=name;res=context.getPackageManager().getResourcesForApplication(pkg);
        int xml=res.getIdentifier("appfilter","xml",pkg);
        if(xml!=0){
            try(XmlResourceParser p=res.getXml(xml)){parse(p);}
        }
        if(exact.isEmpty()){
            try(InputStream in=res.getAssets().open("appfilter.xml")){
                XmlPullParser p=Xml.newPullParser();p.setInput(in,"UTF-8");parse(p);
            }
        }
        if(exact.isEmpty())throw new IOException("no mappings");
    }
    void parse(XmlPullParser p)throws Exception{
        int count=0;
        for(int e=p.getEventType();e!=XmlPullParser.END_DOCUMENT;e=p.next()){
            if(e!=XmlPullParser.START_TAG)continue;
            if(++count>120000)throw new IOException("pack too large");
            boolean cal="calendar".equals(p.getName());
            if(!cal&&!"item".equals(p.getName()))continue;
            String s=p.getAttributeValue(null,"component"),n=p.getAttributeValue(null,cal?"prefix":"drawable");
            if(s==null||n==null||n.length()>256||s.length()>1024)continue;
            if(cal)n+=Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
            if(s.startsWith("ComponentInfo{")&&s.endsWith("}"))s=s.substring(14,s.length()-1);
            ComponentName cn=ComponentName.unflattenFromString(s);
            if(cn==null)continue;
            if(n.startsWith("@drawable/"))n=n.substring(10);
            art.add(n);
            exact.put(cn.flattenToString(),n);
            fallback.putIfAbsent(cn.getPackageName(),n);
        }
    }
    ArrayList<String> catalog(){
        int xml=res.getIdentifier("drawable","xml",pkg);
        try{
            if(xml!=0){try(XmlResourceParser p=res.getXml(xml)){collect(p);}}
            else try(InputStream in=res.getAssets().open("drawable.xml")){
                XmlPullParser p=Xml.newPullParser();p.setInput(in,"UTF-8");collect(p);
            }
        }catch(Exception ignored){}
        ArrayList<String> out=new ArrayList<>();
        for(String name:art)try{if(id(name)!=0)out.add(name);}catch(Exception ignored){}
        return out;
    }
    void collect(XmlPullParser p)throws Exception{
        int i=0;
        for(int e=p.getEventType();e!=XmlPullParser.END_DOCUMENT&&i++<400000;e=p.next()){
            if(e!=XmlPullParser.START_TAG)continue;
            String name=p.getAttributeValue(null,"drawable");
            if(name!=null&&name.length()<256)art.add(name.startsWith("@drawable/")?name.substring(10):name);
        }
    }
    String name(ComponentName cn){
        if(cn==null)return null;
        String s=exact.get(cn.flattenToString());
        return s!=null?s:fallback.get(cn.getPackageName());
    }
    int id(String name){
        if(name==null)return 0;
        int n=res.getIdentifier(name,"drawable",pkg);
        if(n==0)n=res.getIdentifier(name,"mipmap",pkg);
        return n!=0&&pkg.equals(res.getResourcePackageName(n))?n:0;
    }
    ArrayList<String> matches(Context c){
        HashSet<String> seen=new HashSet<>();ArrayList<String> names=new ArrayList<>();
        for(ResolveInfo ri:apps(c.getPackageManager())){
            ActivityInfo a=ri.activityInfo;
            String n=name(new ComponentName(a.packageName,a.name));
            if(n!=null&&id(n)!=0&&seen.add(a.packageName))names.add(n);
        }
        return names;
    }
    Bitmap render(String name,int edge){
        int rid=id(name);if(rid==0)return null;
        Drawable icon=res.getDrawableForDensity(rid,320,null).mutate();
        int w=icon.getIntrinsicWidth(),h=icon.getIntrinsicHeight();
        if(w<=0||h<=0)w=h=edge;
        float scale=(float)edge/Math.max(w,h);
        int x=(edge-Math.round(w*scale))/2,y=(edge-Math.round(h*scale))/2;
        Bitmap image=Bitmap.createBitmap(edge,edge,Bitmap.Config.ARGB_8888);
        icon.setBounds(x,y,edge-x,edge-y);icon.draw(new Canvas(image));
        return image;
    }
}
