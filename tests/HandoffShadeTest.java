package local.zeus.icons;
public final class HandoffShadeTest {
 public static void main(String[] args){
  if(HandoffShade.factor(Float.NaN)!=1f||HandoffShade.factor(Float.POSITIVE_INFINITY)!=1f||HandoffShade.factor(0)!=1f||HandoffShade.factor(-1)!=1f)throw new Error();
  float old=0;int n=0;
  for(int i=1;i<=6000;i++){
   float r=i*.001f,f=HandoffShade.factor(r);
   if(!(f>=old&&f<=1&&f>=0)||r>2.001f&&f!=1||r<1.079f&&f!=0)throw new Error("geometry "+i);old=f;n++;
   for(int a:new int[]{0,1,16,128,255}){int b=Math.round(a*f);if(b<0||b>a)throw new Error("alpha");n++;}
  }System.out.println(n+" native shader checks passed");
 }
}