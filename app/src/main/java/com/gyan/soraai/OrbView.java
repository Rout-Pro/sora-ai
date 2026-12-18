package com.gyan.soraai;
import android.content.Context;import android.graphics.*;import android.view.View;
import java.util.Random;
public class OrbView extends View{
 public static final int IDLE=0,LISTENING=1,THINKING=2,SPEAKING=3;
 private int state=IDLE;private float t=0;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final float[] px=new float[90],py=new float[90],pr=new float[90];
 public OrbView(Context c){super(c);Random r=new Random(42);for(int i=0;i<90;i++){px[i]=r.nextFloat();py[i]=r.nextFloat();pr[i]=1+r.nextFloat()*2.2f;}}
 public void setState(int s){state=s;invalidate();}
 protected void onDraw(Canvas cv){super.onDraw(cv);t+=0.035f;float w=getWidth(),h=getHeight(),cx=w/2,cy=h/2,R=Math.min(w,h)*0.42f;
  int col=state==LISTENING?0xFF34D399:state==THINKING?0xFFF59E0B:state==SPEAKING?0xFFA78BFA:0xFF22D3EE;
  // ambient glow
  p.setStyle(Paint.Style.FILL);RadialGradient g=new RadialGradient(cx,cy,R*1.25f,new int[]{(col&0xFFFFFF)|0x55000000,0x00000000},null,Shader.TileMode.CLAMP);p.setShader(g);cv.drawCircle(cx,cy,R*1.25f,p);p.setShader(null);
  // particles
  for(int i=0;i<90;i++){float x=px[i]*w,y=(py[i]*h+((t*8*(i%3+1))%h))%h;float a=0.25f+0.55f*(0.5f+0.5f*(float)Math.sin(t*2+i));p.setColor((col&0xFFFFFF)|((int)(a*160)<<24));cv.drawCircle(x,y,pr[i],p);}
  float pulse=1f+0.03f*(float)Math.sin(t*2.2f)+(state==SPEAKING?0.035f*(float)Math.sin(t*9):0);
  // rings
  p.setStyle(Paint.Style.STROKE);
  for(int i=0;i<3;i++){p.setStrokeWidth(i==0?2.5f:1.2f);p.setColor((col&0xFFFFFF)|((i==0?200:90)<<24));
   RectF rf=new RectF(cx-R*pulse-i*10,cy-R*pulse-i*10,cx+R*pulse+i*10,cy+R*pulse+i*10);
   float start=(t*(state==THINKING?90:22)*(i%2==0?1:-1)+i*70)%360;cv.drawArc(rf,start,state==THINKING?150:250,false,p);}
  // tick marks
  p.setStrokeWidth(2f);for(int i=0;i<48;i++){double a=i*Math.PI/24+t*0.15;float r1=R+16,r2=R+(i%4==0?28:22);p.setColor((col&0xFFFFFF)|0x66000000);cv.drawLine(cx+(float)Math.cos(a)*r1,cy+(float)Math.sin(a)*r1,cx+(float)Math.cos(a)*r2,cy+(float)Math.sin(a)*r2,p);}
  // wired nodes to the four corner chips
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);
  float[][] pts={{6,h*0.22f},{6,h*0.42f},{6,h*0.62f},{6,h*0.82f}};
  int[] wc={0xFF22D3EE,0xFF4ADE80,0xFFF87171,0xFFCBD5E1};for(int i=0;i<4;i++){p.setColor((wc[i]&0xFFFFFF)|0xCC000000);
   Path wire=new Path();wire.moveTo(cx,cy);wire.quadTo((cx+pts[i][0])/2,pts[i][1],pts[i][0],pts[i][1]);cv.drawPath(wire,p);
   p.setStyle(Paint.Style.FILL);p.setColor(wc[i]);cv.drawCircle(pts[i][0],pts[i][1],4.5f,p);
   p.setStyle(Paint.Style.STROKE);p.setColor(0xFFFFFFFF);cv.drawCircle(pts[i][0],pts[i][1],8f,p);}
  // soft core glow behind character
  float core=R*0.16f*(1+0.18f*(float)Math.sin(t*3.4f));p.setStyle(Paint.Style.FILL);
  RadialGradient cg=new RadialGradient(cx,cy,core*2.2f,new int[]{0xCCFFFFFF,(col&0xFFFFFF)|0x66000000,0x00000000},null,Shader.TileMode.CLAMP);
  p.setShader(cg);cv.drawCircle(cx,cy,core*2.2f,p);p.setShader(null);
  // listening waveform under figure
  if(state==LISTENING||state==SPEAKING){p.setStrokeWidth(3.5f);p.setColor(col);for(int i=-7;i<=7;i++){float bh=8+22*Math.abs((float)Math.sin(t*7+i*0.7f));cv.drawLine(cx+i*11,cy+R+34-bh/2,cx+i*11,cy+R+34+bh/2,p);}}
  postInvalidateDelayed(33);
 }
}
