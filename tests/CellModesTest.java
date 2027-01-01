package local.zeus.icons;
import java.util.Random;
public final class CellModesTest{
 static int n;static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
 public static void main(String[] args){
  Random rand=new Random(5203);
  for(int i=0;i<5000;i++){
   int cw=120+rand.nextInt(280),ch=130+rand.nextInt(280);
   int w=cw+rand.nextInt(70),h=ch+rand.nextInt(60)+34;
   int x=rand.nextInt(w-cw+1),y=rand.nextInt(h-ch-32);
   float ty=y+ch+2,th=28,gap=2,px=rand.nextFloat()*cw,py=rand.nextFloat()*ch;
   int a=-rand.nextInt(250),b=-rand.nextInt(250),c=w+rand.nextInt(250),d=h+rand.nextInt(250);
   for(int pct:new int[]{50,100,105,125,155,200,Integer.MAX_VALUE}){
    CellFit.Result bounded=CellFit.fit(pct,w,h,x,y,cw,ch,px,py,ty,th,gap);
    CellFit.Result free=FreeCellFit.fit(pct,x,y,cw,ch,px,py,ty,th,gap,a,b,c,d);
    for(CellFit.Result q:new CellFit.Result[]{bounded,free}){
     boolean f=q==free;float left=x+px*(1-q.scale)+q.dx,top=y+py*(1-q.scale)+q.dy;
     ok(left>= (f?a:0)-.02f);ok(top>= (f?b:0)-.02f);
     ok(left+cw*q.scale<= (f?c:w)+.02f);ok(top+ch*q.scale<= (f?d:h)+.02f);
     ok(top+ch*q.scale<=ty+q.titleDy+.02f);ok(ty+th+q.titleDy<= (f?d:h)+.02f);
     ok(q.scale>0&&q.scale<=2.001f);
     if(pct==100)ok(q.scale==1&&q.dx==0&&q.dy==0&&q.titleDy==0);
    }
    ok(free.scale>=bounded.scale-.0002f);
   }
  }
  Scales old=new Scales(145,145,120,105,0);ok(!old.freeFolder&&!old.freeWidget&&old.folder==100&&old.widget==100);
  Scales custom=new Scales(145,145,120,105,0,136,141,true,false);
  ok(custom.freeFolder&&!custom.freeWidget&&custom.folder==136&&custom.widget==141);
  Scales twin=new Scales(145,145,120,105,0,136,141,false,true);ok(!twin.freeFolder&&twin.freeWidget);
  CellFit.Result f=CellFit.fit(200,508,550,30,0,447,498,223.5f,249f,-1,0,2);
  CellFit.Result u=FreeCellFit.fit(200,30,0,447,498,223.5f,249f,-1,0,2,-200,-500,1016,2000);
  ok(f.scale<=1.137&&f.scale>1.10f&&Math.abs(u.scale-2)<.001f);
  System.out.println(n+" bounded/free/migration checks passed");
 }
}
