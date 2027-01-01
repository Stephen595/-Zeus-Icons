package local.zeus.icons;
public final class FolderGeometryTest {
 public static void main(String[]args){
   int n=0;
   for(int base=36;base<=400;base+=2)for(float s:new float[]{.5f,.85f,1,1.13f,1.43f,1.5f,1.8f})for(int x=-50;x<1080;x+=27){
     if(!FolderGeometry.valid(s,s,0,0))throw new Error();
     float cx=x+base/2f,cy=312.75f;float d=base*s;
     int[] f=FolderGeometry.round(cx-d/2,cy-d/2,cx+d/2,cy+d/2);
     if(f==null||Math.abs((f[2]-f[0])-d)>.51f||Math.abs((f[3]-f[1])-d)>.51f||
        Math.abs((f[0]+f[2])/2f-cx)>.76f||Math.abs((f[1]+f[3])/2f-cy)>.76f)throw new Error("frame "+base+" "+s);n++;
   }
   if(FolderGeometry.valid(1,1,.1f,0)||FolderGeometry.valid(Float.NaN,1,0,0)||FolderGeometry.round(0,0,900,20)!=null)throw new Error();
   if(!FolderGeometry.near(100,300,233,433,102,301,223,422)||FolderGeometry.near(420,300,553,433,102,301,223,422)||FolderGeometry.near(100,300,300,500,102,301,223,422))throw new Error("anchor identity");n+=3;System.out.println(n+" folder target geometry checks passed");
 }
}