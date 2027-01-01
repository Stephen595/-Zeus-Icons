package local.zeus.icons;
/** Finite, axis-aligned icon geometry only. Non-standard motion falls back to native. */
final class FolderGeometry{
    static boolean valid(float sx,float sy,float kx,float ky){
        return Float.isFinite(sx)&&Float.isFinite(sy)&&Float.isFinite(kx)&&Float.isFinite(ky)&&sx>.25f&&sy>.25f&&sx<=3f&&sy<=3f&&Math.abs(kx)<.015f&&Math.abs(ky)<.015f;
    }
    static boolean near(int l,int t,int r,int b,int L,int T,int R,int B){
        float w=r-l,h=b-t,W=R-L,H=B-T;
        if(w<=0||h<=0||W<=0||H<=0||w/W<.7f||w/W>1.3f||h/H<.7f||h/H>1.3f)return false;
        float limit=Math.max(W,H)*.65f;
        return Math.abs((l+r-L-R)*.5f)<=limit&&Math.abs((t+b-T-B)*.5f)<=limit;
    }
    static int[] round(float l,float t,float r,float b){
        if(!Float.isFinite(l)||!Float.isFinite(t)||!Float.isFinite(r)||!Float.isFinite(b)||r-l<8||b-t<8||r-l>768||b-t>768)return null;
        int x=Math.round(l),y=Math.round(t),w=Math.round(r-l),h=Math.round(b-t);
        if(w<=0||h<=0)return null;return new int[]{x,y,x+w,y+h};
    }
}