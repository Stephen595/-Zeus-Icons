package local.zeus.icons;
public class FitTest {
    public static void main(String[] args) {
        assert "workspace".equals(Fit.area(-100,1,1));
        assert "dock".equals(Fit.area(-101,1,1));
        for(long c:new long[]{-102,-103})assert "dock-recommend".equals(Fit.area(c,1,1));
        for(long c:new long[]{-104,0,45})assert Fit.area(c,1,1)==null;
        assert Fit.area(-100,2,1)==null && Fit.area(-101,1,2)==null;
        assert new Scales(30,200).desk==30 && new Scales(30,200).dock==200;
        for(int a=100;a<=150;a++)for(int b=100;b<=150;b++){
            Scales pair=new Scales(a,b);
            assert pair.forId(-100)==a;
            for(int id=-103;id<=-101;id++)assert pair.forId(id)==b;
            assert pair.forId(42)==100;
        }
        System.out.println("2601 settings pairs passed");
        assert Fit.width(193,447,150,238,544)==234;
        assert Fit.width(193,447,100,238,544)==193;
        for(int z=100;z<=150;z++){
            Scales s=new Scales(125,110,z);
            assert s.desk==125 && s.dock==110 && s.tall==z;
            int width=Fit.width(193,447,z,238,544);
            assert width<=238 && Math.round(width*447f/193)<=544;
        }
        assert new Scales(10000,30000).desk==10000;
        assert Fit.width(172,172,75,238,269)==129;
        assert Fit.geometry(172,150,238,true)==258;
        assert Fit.geometry(172,150,238,false)==238;
        assert Fit.geometry(172,125,215,true)==215;
        assert Fit.geometry(172,300,238,true)==344;
        assert new Scales(123,135,146,180).recent==180;
        assert new Scales(150,150,150).recent==130;
        assert new Scales(150,145,140,100).allApps()==150;
        assert new Scales(150,145,140,100,125).allApps()==125;
        int n=0;
        for(int p=100;p<=150;p++){
            int target=(172*p+50)/100;
            for(int w=150;w<=320;w++)for(int h=140;h<=350;h++){
                int x=Fit.width(172,172,p,w,h);
                assert x==Math.max(172,Math.min(target,Math.min(w,h)));
                n++;
            }
            if(p%10==0)System.out.println(p+"% -> "+Fit.width(172,172,p,300,300));
        }
        System.out.println(n+" fit checks passed");
    }
}


