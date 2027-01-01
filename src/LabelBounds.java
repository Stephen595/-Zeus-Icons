package local.zeus.icons;
final class LabelBounds{
    static float[] fit(float top,float height,float cell,float tolerance){
        if(!Float.isFinite(top)||!Float.isFinite(height)||!Float.isFinite(cell)||height<=0||cell<=0)return null;
        float t=Math.max(1f,Math.min(16f,tolerance)),bottom=top+height;
        if(!Float.isFinite(bottom)||top< -t||bottom>cell+t)return null;
        float a=Math.max(0,top),b=Math.min(cell,bottom);
        return b>a?new float[]{a,b-a}:null;
    }
}
