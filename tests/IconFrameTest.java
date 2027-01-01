package local.zeus.icons;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
public final class IconFrameTest {
    static int checks;
    static void req(boolean t){checks++; if(!t)throw new AssertionError("case "+checks);}
    public static void main(String[] args) {
        float[] dst=new float[4];
        for(int sw:new int[]{172,198,238,258,320,344})
        for(float ox:new float[]{-12.5f,0,6.5f,57})
        for(float oy:new float[]{-8,0,7.25f,29})
        for(int dw:new int[]{171,198,223,238,258,287,320})
        for(int dh:new int[]{171,198,223,238,258,287,320}) {
            req(IconFrame.fit(ox,oy,ox+dw,oy+dh,sw,sw,dst));
            req(dst[0]>=ox-.001&&dst[1]>=oy-.001&&dst[2]<=ox+dw+.001&&dst[3]<=oy+dh+.001);
            req(Math.abs((dst[2]-dst[0])-(dst[3]-dst[1]))<.001);
            req(Math.abs(dst[0]+dst[2]-2*ox-dw)<.001&&Math.abs(dst[1]+dst[3]-2*oy-dh)<.001);
        }
        // Keep the same phase for equal displayed sizes regardless of icon-pack raster density.
        for(int target:new int[]{172,238,258,344}){
            float last=-1;for(int f=target/2;f<3*target;f++){
                float p=IconFrame.phase(f,f,target,target);req(p>=last&&p>=0&&p<=1);last=p;
            }
            req(IconFrame.phase(target,target,target,target)==0);
            req(IconFrame.phase(2*target,2*target,target,target)==1);
        }
        req(IconFrame.phase(Float.NaN,258,258,258)==1);
        req(!IconFrame.fit(0,0,0,40,40,40,dst));
        req(!IconFrame.fit(0,0,40,40,0,40,dst));
        // Raster fixture with transparent corners and four differently coloured landmarks.
        BufferedImage im=new BufferedImage(100,100,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=im.createGraphics();g.setColor(Color.BLACK);g.fillRoundRect(0,0,100,100,20,20);
        g.setColor(Color.RED);g.fillRect(96,44,4,12);g.setColor(Color.GREEN);g.fillRect(44,96,12,4);
        g.setColor(Color.CYAN);g.fillRect(0,44,4,12);g.setColor(Color.YELLOW);g.fillRect(44,0,12,4);g.dispose();
        for(int[] frame:new int[][]{{12,8,212,208},{9,0,249,210},{4,7,212,249},{21,11,279,269}}){
            req(IconFrame.fit(frame[0],frame[1],frame[2],frame[3],100,100,dst));
            BufferedImage result=new BufferedImage(320,320,BufferedImage.TYPE_INT_ARGB);
            Graphics2D draw=result.createGraphics();draw.translate(dst[0],dst[1]);draw.scale((dst[2]-dst[0])/100,(dst[3]-dst[1])/100);draw.drawImage(im,0,0,null);draw.dispose();
            double dx=dst[2]-dst[0],dy=dst[3]-dst[1];double[][] samples={{.98,.5},{.5,.98},{.02,.5},{.5,.02}};
            int[] colors={Color.RED.getRGB(),Color.GREEN.getRGB(),Color.CYAN.getRGB(),Color.YELLOW.getRGB()};
            for(int i=0;i<4;i++) req(result.getRGB((int)(dst[0]+samples[i][0]*dx),(int)(dst[1]+samples[i][1]*dy))==colors[i]);
            req(result.getRGB((int)Math.ceil(dst[0]),(int)Math.ceil(dst[1]))==0);
        }
        System.out.println("Icon frame geometry + ARGB regression checks: "+checks);
    }
}