package local.zeus.icons;
import java.util.Arrays;
/** Only logical local layout + preferences; transient workspace animation is not part of the key. */
final class WidgetPin{
    static final class Key{
        final int request;final boolean crop;final int[] geometry;
        Key(int pct,boolean cr,int... dims){request=pct;crop=cr;geometry=dims.clone();}
        boolean same(Key b){return b!=null&&request==b.request&&crop==b.crop&&Arrays.equals(geometry,b.geometry);}
    }
}
