package local.zeus.icons;
final class FolderPreviewPlanTest {
 public static void main(String[] args){
  int n=0;
  for(int w=45;w<=320;w+=5)for(float s:new float[]{.5f,.8f,1f,1.13f,1.43f,1.5f,1.75f,2f})for(float px:new float[]{0f,w*.25f,w*.5f,w})for(float delta:new float[]{-.20f,-.1f,0f,.1f,.2f}){
     float h=w,baseX=64,baseY=1378,x=baseX+w*delta,y=baseY-h*delta;
     FolderPreviewPlan p=FolderPreviewPlan.fit(baseX,baseY,w,h,px,px,x,y,x+w*s,y+h*s);
     if(p==null||Math.abs(p.scale-s)>.0001f)throw new Error("fit");
     float resultX=baseX+(1-p.scale)*px+p.tx,resultY=baseY+(1-p.scale)*px+p.ty;
     if(Math.abs(resultX-x)>.001f||Math.abs(resultY-y)>.001f)throw new Error("anchor");n+=2;
  }
  FolderPreviewPlan shown=FolderPreviewPlan.fit(64,1378,118,118,59,59,64,1378,197,1511);
  if(shown==null||Math.abs(shown.scale-133f/118)>.001f||Math.abs(shown.tx-7.5f)>.01f||Math.abs(shown.ty-7.5f)>.01f)throw new Error("observed phone jump");
  if(FolderPreviewPlan.fit(64,1378,118,118,59,59,300,1378,433,1511)!=null||FolderPreviewPlan.fit(64,1378,118,118,59,59,64,1378,197,1700)!=null||FolderPreviewPlan.fit(Float.NaN,1378,118,118,59,59,64,1378,197,1511)!=null)throw new Error("fallback");
  System.out.println((n+4)+" folder miniature endpoint checks passed");
 }
}
