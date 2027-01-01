package local.zeus.icons;
public final class WidgetPinTest{
  public static void main(String[] args){
    int n=0;for(int pct=105;pct<=200;pct+=5)for(int w=200;w<=1000;w+=25)for(int y=0;y<=1200;y+=50){
      int[] dims={508,550,30,y,30,3,w,228,1080,2134};
      for(boolean crop:new boolean[]{false,true}){
        WidgetPin.Key original=new WidgetPin.Key(pct,crop,dims);
        if(!original.same(new WidgetPin.Key(pct,crop,dims.clone())))throw new Error();n++;
        if(original.same(new WidgetPin.Key(pct-1,crop,dims))||original.same(new WidgetPin.Key(pct,!crop,dims)))throw new Error();n+=2;
        for(int k=0;k<dims.length;k++){int[] change=dims.clone();change[k]++;if(original.same(new WidgetPin.Key(pct,crop,change)))throw new Error();n++;}
      }
    }System.out.println(n+" logical pose preservation checks passed");
  }
}
