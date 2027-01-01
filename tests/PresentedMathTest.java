package local.zeus.icons;
import java.util.Random;
public final class PresentedMathTest {
 static int n;static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
 public static void main(String[] args){
  Random rand=new Random(5905);
  for(int i=0;i<18000;i++){
    float s=.5f+rand.nextFloat()*1.5f,angle=rand.nextFloat()*6.28f;
    ok(Math.abs(PresentedMath.columnScale(s*(float)Math.cos(angle),s*(float)Math.sin(angle))-s)<.00001f);
    int w=100+rand.nextInt(950),h=100+rand.nextInt(1000);
    float vw=Math.min(w*s,400+rand.nextInt(650)),vh=h*s;
    ok(PresentedMath.shown(vw,w,1)<=PresentedMath.pct(s));
    ok(PresentedMath.shown(vh,h,1)==PresentedMath.pct(s));
  }
  ok(PresentedMath.shown(1016,955,1)==106);
  ok(PresentedMath.shown(321,228,1)==141);
  ok(PresentedMath.pct(1.43f)==143&&PresentedMath.shown(447,447,1)==100);
  ok(!PresentedMath.normalRoot(.9f,.9f,0,0)&&PresentedMath.normalRoot(1,1,0,0));
  System.out.println(n+" actual geometry checks passed");
 }
}
