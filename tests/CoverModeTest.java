package local.zeus.icons;
import java.util.Random;
public final class CoverModeTest {
 static long n;static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
 public static void main(String[] args){
  Random rand=new Random(6314);
  int cropCases=0;
  for(int i=0;i<8000;i++){
   int cw=120+rand.nextInt(950),ch=90+rand.nextInt(380);
   int w=cw+rand.nextInt(30),h=ch+rand.nextInt(40)+32;
   int x=rand.nextInt(w-cw+1),y=rand.nextInt(h-ch-30);
   float titleY=y+ch+2,titleH=22,gap=2,px=rand.nextFloat()*cw,py=rand.nextFloat()*ch;
   int left=-rand.nextInt(75),top=-rand.nextInt(350),right=w+rand.nextInt(75),bottom=h+rand.nextInt(450);
   for(int pct:new int[]{50,100,105,125,141,175,200,Integer.MAX_VALUE}){
    WidgetCover.Result rr=WidgetCover.fit(pct,x,y,cw,ch,px,py,titleY,titleH,gap,left,top,right,bottom);
    CellFit.Result r=rr.visual;
    CellFit.Result fit=WidgetCover.fitCentered(pct,x,y,cw,ch,px,py,titleY,titleH,gap,left,top,right,bottom);
    float l=x+px*(1-r.scale)+r.dx,t=y+py*(1-r.scale)+r.dy;
    float vl=l+rr.clipLeft*r.scale,vr=l+rr.clipRight*r.scale,vt=t+rr.clipTop*r.scale,vb=t+rr.clipBottom*r.scale;
    ok(r.scale>=fit.scale-.002f&&r.scale>0&&r.scale<=2.001f);
    ok(rr.clipLeft>=0&&rr.clipRight<=cw&&rr.clipRight>rr.clipLeft&&rr.clipTop>=0&&rr.clipBottom<=ch&&rr.clipBottom>rr.clipTop);
    ok(vl>=left-.02f&&vr<=right+.02f&&vt>=top-.02f&&vb<=bottom+.02f);
    ok(vb<=titleY+r.titleDy+.02f&&titleY+r.titleDy+titleH<=bottom+.02f);
    if(rr.cropped){cropCases++;
      ok(vr-vl>=Math.min(right,l+cw*r.scale)-Math.max(left,l)-2*r.scale-.02f);
      ok(vb-vt>=Math.min(bottom-titleH-gap,t+ch*r.scale)-Math.max(top,t)-2*r.scale-.02f);
      ok(Math.abs(l+cw*r.scale*.5f-x-cw*.5f)<.003f&&Math.abs(t+ch*r.scale*.5f-y-ch*.5f)<.003f);
    }else ok(rr.clipLeft==0&&rr.clipRight==cw&&rr.clipTop==0&&rr.clipBottom==ch);
    if(pct==100)ok(r.scale==1&&r.dx==0&&r.dy==0&&r.titleDy==0&&!rr.cropped);
   }
  }
  // Real measured width from launcher. 141% no distortion and contained actual overflow.
  CellFit.Result free=WidgetCover.fitCentered(141,30,0,955,228,477.5f,114,-1,0,2,0,-200,1016,700);
  WidgetCover.Result crop=WidgetCover.fit(141,30,0,955,228,477.5f,114,-1,0,2,0,-200,1016,700);
  ok(Math.round(free.scale*100)==106);ok(Math.round(crop.visual.scale*100)==141);ok(crop.cropped);
  ok(Math.round((crop.clipRight-crop.clipLeft)*crop.visual.scale)<=1016);
  ok(Math.round((crop.clipBottom-crop.clipTop)*crop.visual.scale)==321);
  Scales old=new Scales(145,145,120,105,0,143,141,true,true);ok(!old.cropWidget);
  Scales newer=new Scales(145,145,120,105,0,143,141,true,true,true);ok(newer.cropWidget&&newer.freeWidget&&newer.widget==141);
  System.out.println(n+" cover geometry/migration checks passed; cropped cases="+cropCases+"; real wide fit106% vs crop141%, height228->321 where room permits");
 }
}
