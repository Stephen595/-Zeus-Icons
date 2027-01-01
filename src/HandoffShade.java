package local.zeus.icons;
final class HandoffShade {
 // Dim surface belongs to app card, not to the app icon; remove it only at the end of the spring.
 static float factor(float ratio){
  if(!(ratio>0)||Float.isInfinite(ratio))return 1f;
  float t=Math.max(0,Math.min(1,(ratio-1.08f)/.92f));
  return t*t*(3-2*t);
 }
}
