package local.zeus.icons;

final class Fit {
    // Keep actual drawable bounds in sync with transition dimensions.
    // Only the overflow beyond 2x needs a transform, to avoid very large buffers.
    static int geometry(int base,int percent,int fitted,boolean free){
        if(!free)return fitted;
        return Math.max(1,(int)Math.round(base*Math.min(200,percent)/100.0));
    }
    static String area(long container, int x, int y) {
        if(x!=1 || y!=1) return null;
        if(container==-100L) return "workspace";
        if(container==-101L) return "dock";
        if(container==-102L || container==-103L) return "dock-recommend";
        return null;
    }
    // Never shrink below stock if the launcher reports an undersized cell.
    static int width(int base,int height,int percent,int availableW,int availableH) {
        if(percent<100)return Math.max(1,Math.round(base*(percent/100f)));
        if(availableW<=base || availableH<=height) return base;
        int target=Math.round(base*(percent/100f));
        return Math.min(target, Math.min(availableW,(int)((long)availableH*base/height)));
    }
}
