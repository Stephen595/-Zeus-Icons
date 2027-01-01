package local.zeus.icons;
import java.util.Random;
public final class CellFitTest {
    static int checks=0;static void ok(boolean b){if(!b)throw new AssertionError("case "+checks);checks++;}
    public static void main(String[] args){
        Random random=new Random(5329);
        for(int i=0;i<2400;i++){
            int w=140+random.nextInt(430),h=250+random.nextInt(720),cw=32+random.nextInt(w-31),ch=30+random.nextInt(h-70);
            int x=random.nextInt(w-cw+1),y=random.nextInt(h-ch-39);
            float titleY=y+ch+2,titleH=28,gap=2;
            float px=random.nextFloat()*cw,py=random.nextFloat()*ch;
            for(int f:new int[]{50,88,100,101,120,157,200,Integer.MAX_VALUE}){
                CellFit.Result r=CellFit.fit(f,w,h,x,y,cw,ch,px,py,titleY,titleH,gap);
                float lx=x+px*(1-r.scale)+r.dx,ty=y+py*(1-r.scale)+r.dy;
                ok(lx>=-.01f&&lx+cw*r.scale<=w+.01f);ok(ty>=-.01f&&ty+ch*r.scale<=h+.01f);
                ok(ty+ch*r.scale<=titleY+r.titleDy+.01f);ok(titleY+r.titleDy+titleH<=h+.01f);
                ok(r.scale>=0&&r.scale<=2.00001f);if(f==100)ok(r.scale==1&&r.dx==0&&r.dy==0&&r.titleDy==0);
            }
        }
        CellFit.Result full=CellFit.fit(150,300,450,0,0,300,450,10,20,-1,0,2);
        ok(full.scale==1&&full.dx==0&&full.dy==0);
        CellFit.Result loose=CellFit.fit(150,300,350,55,0,172,172,86,86,176,24,2);
        ok(Math.abs(loose.scale-1.5f)<.00001f&&loose.titleDy>0);
        Scales m=new Scales(145,146,120,105,0);ok(m.folder==100&&m.widget==100&&m.allApps()==145);
        Scales n=new Scales(145,146,120,105,129,111,165);ok(n.folder==111&&n.widget==165&&n.allApps()==129&&n.tall==120);
        System.out.println(checks+" geometry/migration checks passed");
    }
}
