package local.zeus.icons;
import java.util.Random;
public final class WidgetCenterTest {
 static long n;static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
 static void center(CellFit.Result r,float px,float py,int cw,int ch){
  ok(Math.abs(r.dx+(px-cw*.5f)*(1-r.scale))<.002f);
  ok(Math.abs(r.dy+(py-ch*.5f)*(1-r.scale))<.002f);
 }
 public static void main(String[] args){
  Random rand=new Random(6301);int clipped=0;
  for(int i=0;i<8000;i++){
   int cw=120+rand.nextInt(950),ch=90+rand.nextInt(380);
   int w=cw+rand.nextInt(30),h=ch+rand.nextInt(40)+32;
   int x=rand.nextInt(w-cw+1),y=rand.nextInt(h-ch-30);
   float titleY=y+ch+2,titleH=22,gap=2,px=rand.nextFloat()*cw,py=rand.nextFloat()*ch;
   int left=-rand.nextInt(75),top=-rand.nextInt(350),right=w+rand.nextInt(75),bottom=h+rand.nextInt(450);
   for(int pct:new int[]{50,100,105,110,141,175,200,Integer.MAX_VALUE}){
    CellFit.Result normal=WidgetCover.fitCentered(pct,x,y,cw,ch,px,py,titleY,titleH,gap,left,top,right,bottom);
    WidgetCover.Result rr=WidgetCover.fit(pct,x,y,cw,ch,px,py,titleY,titleH,gap,left,top,right,bottom);
    CellFit.Result r=rr.visual;
    center(normal,px,py,cw,ch);center(r,px,py,cw,ch);
    ok(r.scale>=normal.scale-.001f&&r.scale>0&&r.scale<=2.001f);
    ok(rr.clipLeft>=0&&rr.clipRight<=cw&&rr.clipRight>rr.clipLeft);
    ok(rr.clipTop>=0&&rr.clipBottom<=ch&&rr.clipBottom>rr.clipTop);
    float l=x+px*(1-r.scale)+r.dx,t=y+py*(1-r.scale)+r.dy;
    float vl=l+rr.clipLeft*r.scale,vr=l+rr.clipRight*r.scale,vt=t+rr.clipTop*r.scale,vb=t+rr.clipBottom*r.scale;
    ok(vl>=left-.02f&&vr<=right+.02f&&vt>=top-.02f&&vb<=bottom+.02f);
    ok(Math.abs(l+cw*r.scale*.5f-(x+cw*.5f))<.003f&&Math.abs(t+ch*r.scale*.5f-(y+ch*.5f))<.003f);
    ok(vb<=titleY+r.titleDy+.02f&&titleY+r.titleDy+titleH<=bottom+.02f);
    float nl=x+px*(1-normal.scale)+normal.dx,nt=y+py*(1-normal.scale)+normal.dy;
    ok(nl>=left-.02f&&nl+cw*normal.scale<=right+.02f&&nt>=top-.02f&&nt+ch*normal.scale<=bottom+.02f);
    // Each clipping edge independently removes only actual overflow; round inward <= one local pixel.
    if(pct>100){
      ok(Math.abs(r.scale-CellFit.pct(pct)*.01f)<.0002f);
      float capY=bottom-titleH-gap;
      ok(Math.abs(vl-Math.max(left,l))<=r.scale+.02f);
      ok(Math.abs(vr-Math.min(right,l+cw*r.scale))<=r.scale+.02f);
      ok(Math.abs(vt-Math.max(top,t))<=r.scale+.02f);
      ok(Math.abs(vb-Math.min(capY,t+ch*r.scale))<=r.scale+.02f);
      if(t>=top)ok(rr.clipTop==0);if(t+ch*r.scale<=capY)ok(rr.clipBottom==ch);
      if(l>=left)ok(rr.clipLeft==0);if(l+cw*r.scale<=right)ok(rr.clipRight==cw);
    }
    if(rr.cropped){clipped++;ok(r.scale>1&&(rr.clipLeft>0||rr.clipTop>0||rr.clipRight<cw||rr.clipBottom<ch));}
    else ok(rr.clipLeft==0&&rr.clipRight==cw&&rr.clipTop==0&&rr.clipBottom==ch);
   }
  }
  // Existing measured wide widget at page top; old 110% clamp shifted midpoint by 11.4px.
  CellFit.Result old=FreeCellFit.fit(110,30,0,955,228,477.5f,114,-1,0,2,0,0,1080,2134);
  ok(Math.abs(old.dy-11.4f)<.01f);
  CellFit.Result fit=WidgetCover.fitCentered(110,30,0,955,228,477.5f,114,-1,0,2,0,0,1080,2134);
  ok(fit.scale==1&&fit.dy==0);
  WidgetCover.Result cr=WidgetCover.fit(150,30,0,955,228,477.5f,114,-1,0,2,0,0,1080,2134);
  ok(Math.round(cr.visual.scale*100)==150);ok(cr.visual.dy==0&&cr.clipTop==38&&cr.clipBottom==228);
  ok(Math.round((cr.clipBottom-cr.clipTop)*cr.visual.scale)==285);
  WidgetCover.Result slight=WidgetCover.fit(110,30,0,955,228,477.5f,114,-1,0,2,0,0,1080,2134);
  ok(Math.round(slight.visual.scale*100)==110&&slight.visual.dy==0&&slight.clipBottom==228);
  ok(Math.round((slight.clipBottom-slight.clipTop)*slight.visual.scale)>=238);
  CellFit.Result second=WidgetCover.fitCentered(110,62,180,955,228,477.5f,114,-1,0,2,0,0,1080,2134);
  ok(Math.round(second.scale*100)==110&&Math.abs(second.dy)<.0001f);
  System.out.println(n+" anchor/boundary checks passed; cropped cases="+clipped+"; old top 110% drift +11.4px -> zero, 150% visible height 228->285");
 }
}
