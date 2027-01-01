package local.zeus.icons;
public final class FolderCloseMathTest{
 public static void main(String[] args){
  int checks=0;
  for(int w=72;w<=500;w+=4)for(float s:new float[]{.5f,.8f,1f,1.13f,1.43f,1.5f,1.9f,2f})for(int y=-48;y<=200;y+=8){
    float h=w*1.12f,desiredW=w*s,desiredH=h*s;
    float factor=FolderCloseMath.factor(w,h,desiredW,desiredH);
    if(Math.abs(factor-s)>.0001f)throw new Error();checks++;
    float l=300,y0=200+y,left=326,top=212+y;
    float sl=l+w*(1-factor)/2,st=y0+h*(1-factor)/2;
    float dx=left-sl,dy=top-st;if(!FolderCloseMath.shift(dx,dy,desiredW,desiredH))continue;
    if(!FolderCloseMath.matches(sl+dx,st+dy,sl+dx+w*factor,st+dy+h*factor,left,top,left+desiredW,top+desiredH))throw new Error();checks++;
  }
  if(Math.abs(FolderCloseMath.factor(447,447,505,505)-505f/447f)>.001f||!Float.isNaN(FolderCloseMath.factor(447,447,505,700))||FolderCloseMath.shift(2000,0,505,505)||FolderCloseMath.axis(1,1,.1f,0))throw new Error();
  System.out.println((checks+4)+" folder handoff geometry checks passed");
 }
}