package local.zeus.icons;
public final class LabelBoundsTest {
    public static void main(String[] args){
        float[] actual=LabelBounds.fit(506,48,550,5.333f);
        if(actual==null||actual[0]!=506||actual[1]!=44)throw new Error("observed native folder");
        int n=0;
        for(int cell=40;cell<=800;cell+=5)for(int h=10;h<=38&&h<cell;h+=4)for(int tail=-12;tail<=12;tail++){
            float y=cell-h+tail;float[] p=LabelBounds.fit(y,h,cell,5.4f);
            if(tail<=5&&y>=-5.4f){if(p==null||p[0]<0||p[1]<=0||p[0]+p[1]>cell)throw new Error("valid label");}
            else if(p!=null)throw new Error("oversized label");n++;
        }
        if(LabelBounds.fit(Float.NaN,10,40,5)!=null||LabelBounds.fit(-7,30,40,5)!=null)throw new Error();
        System.out.println(n+" native label boundary checks passed");
    }
}
