package local.zeus.icons;
final class FolderGridEndpointTest{
 public static void main(String[] args){int n=0;
  for(int w=90;w<=420;w+=5)for(float old:new float[]{.18f,.32f,.5f,.7f,1f})for(float factor:new float[]{.5f,.8f,1f,1.13f,1.43f,1.8f,2f})for(float pivot:new float[]{0,w*.5f,w*.9f})for(float shift:new float[]{-.12f,0f,.12f}){
    float rootX=50,rootY=300,iconX=20,iconY=5,dx=30,dy=110;
    float a=rootX+pivot+old*(iconX-pivot)+dx,b=rootY+pivot+old*(iconY-pivot)+dy,base=w*old;
    float L=a+shift*base,T=b-shift*base,R=L+base*factor,B=T+base*factor;
    FolderGridEndpoint p=FolderGridEndpoint.fit(rootX,rootY,pivot,pivot,iconX,iconY,w,w,old,old,dx,dy,L,T,R,B);
    if(p==null)throw new Error("fit");float x=rootX+pivot+p.sx*(iconX-pivot)+p.tx,y=rootY+pivot+p.sy*(iconY-pivot)+p.ty;
    if(Math.abs(x-L)>.002||Math.abs(y-T)>.002||Math.abs(p.sx*w-(R-L))>.002||Math.abs(p.sy*w-(B-T))>.002)throw new Error("endpoint");n+=4;
  }
  FolderGridEndpoint shown=FolderGridEndpoint.fit(0,0,90,90,20,0,236,236,.5f,.5f,9,1333,64,1378,197,1511);
  if(shown==null||Math.abs(shown.sx-133f/236)>.001f)throw new Error("observed case");
  if(FolderGridEndpoint.fit(0,0,50,50,0,0,200,200,.59f,.59f,0,0,1000,0,1133,133)!=null||FolderGridEndpoint.fit(0,0,50,50,0,0,200,200,.59f,.59f,0,0,0,0,133,400)!=null)throw new Error("reject implausible");
  System.out.println((n+3)+" folder grid visible endpoint checks passed");
 }
}
