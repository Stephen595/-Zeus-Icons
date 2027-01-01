package local.zeus.icons;

final class Scales {
    static final String HOME="com.miui.home", ACTION="local.zeus.icons.APPLY",
        PERMISSION="local.zeus.icons.CONTROL", URI="content://local.zeus.icons.settings/scales",
        DESK="desk", DOCK="dock", TALL="tall", RECENT="recents", DRAWER="drawer", FOLDER="folder", WIDGET="widget", FREE_FOLDER="freeFolder",FREE_WIDGET="freeWidget",CROP_WIDGET="cropWidget";
    static final Scales DEFAULT=new Scales(115,115);
    final int desk,dock,tall,recent,drawer,folder,widget;
    final boolean freeFolder,freeWidget,cropWidget;
    Scales(int a,int b){this(a,b,150);}
    Scales(int a,int b,int c){this(a,b,c,130);}
    Scales(int a,int b,int c,int r){this(a,b,c,r,0);}
    Scales(int a,int b,int c,int r,int list){this(a,b,c,r,list,100,100);}
    Scales(int a,int b,int c,int r,int list,int folders,int widgets){this(a,b,c,r,list,folders,widgets,false,false);}
    Scales(int a,int b,int c,int r,int list,int folders,int widgets,boolean ff,boolean fw){this(a,b,c,r,list,folders,widgets,ff,fw,false);}
    Scales(int a,int b,int c,int r,int list,int folders,int widgets,boolean ff,boolean fw,boolean crop){freeFolder=ff;freeWidget=fw;cropWidget=crop;folder=CellFit.pct(folders);widget=CellFit.pct(widgets);drawer=list<=0?0:list;recent=limit(r);tall=limit(c);desk=limit(a);dock=limit(b);}
    static int limit(int x){return Math.max(1,x);}
    int allApps(){return drawer==0?desk:drawer;}
    int forId(long id){
        if(id==-100)return desk;
        if(id==-101||id==-102||id==-103)return dock;
        return 100;
    }
}
