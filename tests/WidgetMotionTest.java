package local.zeus.icons;
import java.util.Random;
public final class WidgetMotionTest {
 static int n;static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
 static WidgetRouteMath.Box b(int l,int t,int r,int d){return new WidgetRouteMath.Box(l,t,r,d);}
 public static void main(String[] args){
  Random rand=new Random(6403);
  for(int i=0;i<16000;i++){
   WidgetRouteMath.Box stock=b(rand.nextInt(300),rand.nextInt(300),500+rand.nextInt(400),500+rand.nextInt(350));
   WidgetRouteMath.Box visible=b(stock.l-rand.nextInt(120),stock.t-rand.nextInt(120),stock.r+rand.nextInt(120),stock.b+rand.nextInt(120));
   WidgetRouteMath.Box src=b(stock.l-1-rand.nextInt(100),stock.t+3,stock.r-rand.nextInt(80),stock.b-3);
   WidgetRouteMath.Box repair=WidgetRouteMath.repair(stock,visible,src,true,true);
   ok(repair!=null&&stock.contains(repair)&&visible.contains(repair)&&src.contains(repair));
   ok(WidgetRouteMath.repair(stock,visible,src,false,true)==null);
   ok(WidgetRouteMath.repair(stock,visible,src,true,false)==null);
   ok(WidgetRouteMath.repair(stock,visible,b(stock.l+1,stock.t+1,stock.r-1,stock.b-1),true,true)==null);
   ok(WidgetRouteMath.repair(stock,visible,b(stock.r+1,stock.t,stock.r+40,stock.b),true,true)==null);
   ok(WidgetRouteMath.repair(stock,visible,null,true,true)==null);
  }
  WidgetRouteMath.Box square=b(0,0,508,550),visible=b(0,0,514,535),expandedSource=b(-20,10,514,535);
  WidgetRouteMath.Box r=WidgetRouteMath.repair(square,visible,expandedSource,true,true);
  ok(r!=null&&r.r==508&&r.b==535&&r.l==0);
  System.out.println(n+" native widget routing checks passed");
 }
}
