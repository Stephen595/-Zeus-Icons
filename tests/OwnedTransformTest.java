package local.zeus.icons;
public final class OwnedTransformTest {
  public static void main(String[] args){
    int n=0;
    for(float scale:new float[]{.5f,.85f,1,1.10f,1.43f,1.5f,2})
    for(float dx:new float[]{-279,-65,0,85,269})
    for(float dy:new float[]{-320,-88,0,17,200})
    for(float text:new float[]{0,42,183})
    for(int mask=0;mask<32;mask++){
      float sx=(mask&1)==0?1:scale,sy=(mask&2)==0?1:scale,x=(mask&4)==0?0:dx,y=(mask&8)==0?0:dy,t=(mask&16)==0?0:text;
      if(!(OwnedTransform.accept(sx,scale,1)&&OwnedTransform.accept(sy,scale,1)&&OwnedTransform.accept(x,dx,0)&&OwnedTransform.accept(y,dy,0)&&OwnedTransform.accept(t,text,0)))throw new Error();n++;
      if(OwnedTransform.accept(scale+3,scale,1)||OwnedTransform.accept(dx+999,dx,0)||OwnedTransform.accept(Float.NaN,scale,1))throw new Error();n+=3;
    }
    System.out.println(n+" partial-native-reset ownership checks passed");
  }
}
