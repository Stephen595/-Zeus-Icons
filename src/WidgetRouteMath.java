package local.zeus.icons;
/** Routing geometry only; never alters an Intent, pending intent, source view, or launch flags. */
final class WidgetRouteMath {
    static final class Box {
        final int l,t,r,b;
        Box(int a,int c,int d,int e){l=a;t=c;r=d;b=e;}
        int width(){return r-l;}int height(){return b-t;}
        boolean valid(){return r>l&&b>t;}
        boolean contains(Box o){return o!=null&&valid()&&o.valid()&&l<=o.l&&t<=o.t&&r>=o.r&&b>=o.b;}
        Box intersect(Box o){
            if(o==null||!valid()||!o.valid())return null;
            Box x=new Box(Math.max(l,o.l),Math.max(t,o.t),Math.min(r,o.r),Math.min(b,o.b));
            return x.valid()?x:null;
        }
    }
    /** Return a copied source rect subset only for a proven resized widget and failed native containment. */
    static Box repair(Box stock,Box visible,Box source,boolean exactWidget,boolean providerGate){
        if(!exactWidget||!providerGate||stock==null||visible==null||source==null||!source.valid()||stock.contains(source))return null;
        Box inside=source.intersect(stock);
        return inside==null?null:inside.intersect(visible);
    }
}
