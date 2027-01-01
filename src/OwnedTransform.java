package local.zeus.icons;
final class OwnedTransform {
    static boolean accept(float value,float previous,float identity){
        if(!Float.isFinite(value)||!Float.isFinite(previous))return false;
        return Math.abs(value-previous)<.001f||Math.abs(value-identity)<.001f;
    }
}
