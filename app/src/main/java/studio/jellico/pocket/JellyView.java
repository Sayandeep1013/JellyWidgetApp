package studio.jellico.pocket;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.*;

import java.util.*;

/** Native preview with independent damped motion for each digit. */
public class JellyView extends View {
    private final int kind;
    private final Paint paint=new Paint(3);
    private final Map<Integer,Drawable> art=new HashMap<>();
    private final float[] dx=new float[4], dy=new float[4], vx=new float[4], vy=new float[4];
    private float x0,y0,tx,ty;
    private int finger=-1;
    private long last,started;
    private boolean launching;
    private boolean dragged;
    private State state;

    public JellyView(Context c,int type){
        super(c);
        kind=type;
        state=Widgets.read(c);
        setClickable(true);
        setContentDescription(new String[]{"Stretch clock","Toggle focus","Log water"}[type]);
    }
    void sync(State next){state=next;invalidate();}
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=e.getX(),y=e.getY();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                finger=kind==0?Math.min(3,Math.max(0,(int)(4*x/getWidth()))):0;
                x0=x;y0=y;dragged=false;tx=ty=0;
                vy[finger]=getHeight()*.9f;
                getParent().requestDisallowInterceptTouchEvent(true);
                break;
            case MotionEvent.ACTION_MOVE:
                tx=x-x0;ty=y-y0;
                dragged|=Math.hypot(tx,ty)>ViewConfiguration.get(getContext()).getScaledTouchSlop();
                break;
            case MotionEvent.ACTION_UP:
                if(!dragged)performClick();
                finger=-1;
                break;
            case MotionEvent.ACTION_CANCEL:finger=-1;break;
        }
        invalidate();return true;
    }
    @Override public boolean performClick(){
        started=SystemClock.uptimeMillis();
        launching=kind==1 && state.end==0;
        invalidate();
        return super.performClick();
    }
    private void sprite(Canvas g,int res,int j,float x,float y,float w,float h){
        Drawable d=art.computeIfAbsent(res,r->getContext().getDrawable(r));
        float scale=Math.min(w/d.getIntrinsicWidth(),h/d.getIntrinsicHeight());
        int a=Math.round(scale*d.getIntrinsicWidth()/2),b=Math.round(scale*d.getIntrinsicHeight()/2);
        g.save();
        if(j>=0){
            float u=(float)Math.tanh(dx[j]/w),v=(float)Math.tanh(dy[j]/h);
            g.translate(x+u*w*.42f,y+v*h*.45f);
            g.rotate(u*13);
            float stretch=.3f*(Math.abs(u)-Math.abs(v));
            g.scale(1+stretch,1-stretch);
        }else g.translate(x,y);
        d.setBounds(-a,-b,a,b);
        d.draw(g);g.restore();
    }
    @Override protected void onDraw(Canvas g){
        float w=getWidth(),h=getHeight();
        long now=SystemClock.uptimeMillis();
        float dt=Math.min(48,now-last)/4000f;
        last=now;
        boolean moving=false;
        for(int j=0;j<4;j++){
            for(int k=0;k<4;k++){
                float damp=j==finger?27:11;
                vx[j]+=(((j==finger?tx:0)-dx[j])*210-damp*vx[j])*dt;
                vy[j]+=(((j==finger?ty:0)-dy[j])*210-damp*vy[j])*dt;
                dx[j]+=vx[j]*dt;dy[j]+=vy[j]*dt;
            }
            moving|=Math.abs(vx[j])+Math.abs(vy[j])+Math.abs(dx[j])+Math.abs(dy[j])>.15;
        }
        int base=new int[]{0xffffd9e2,0xffc3f4df,0xffccecff}[kind];
        RectF box=new RectF(0,0,w,h);
        float radius=Math.min(w,h)*.18f;
        Path clip=new Path();clip.addRoundRect(box,radius,radius,Path.Direction.CW);g.clipPath(clip);
        if(!state.clear){paint.setColor(base);g.drawRoundRect(box,radius,radius,paint);}
        float t=(now-started)/1000f;
        if(kind==0){
            String digits=state.digits(System.currentTimeMillis());
            for(int i=0;i<4;i++)sprite(g,Widgets.STILL[digits.charAt(i)-48],i,
                w*(.125f+i*.218f+(i>=2?.096f:0)),h*.5f,w*.25f,h*.85f);
            sprite(g,R.drawable.orb,-1,w*.5f,h*.48f,w*.115f,w*.115f);
        }else{
            boolean water=kind==2;
            if(water&&!state.clear){
                float level=h*(.91f-.102f*state.glasses);
                if(started>0 && t<1.15f && state.glasses>0)
                    level+=h*.102f*(float)(Math.exp(-6*t)*Math.cos(6*t));
                Path path=new Path();path.moveTo(0,h);
                for(int i=0;i<=96;i++){
                    double u=i/96.,r=Math.abs(u-.5)-.8*t;
                    double reflected=1-Math.abs(u-.5)-.8*t;
                    double y=level+h*(.019*Math.sin(6.28*u+state.glasses)-.13*Math.exp(-r*r*90-2.8*t)*Math.cos(25*r));
                    path.lineTo((float)(u*w),(float)y);
                }
                path.lineTo(w,h);path.close();
                paint.setShader(new LinearGradient(0,level,0,h,0xff38b5ff,0xff88ddff,Shader.TileMode.CLAMP));
                g.drawPath(path,paint);paint.setShader(null);
            }
            float lift=0;
            if(started>0 && t<1.15f){
                moving=true;
                if(launching)lift=t<.5?-4*t*t:(float)Math.pow((1.15-t)/.65,3);
                else lift=(float)(.16*Math.cos(t*13)*Math.exp(-4*t));
            }
            sprite(g,water?R.drawable.drop:R.drawable.rocket,0,w*.5f,h*(.405f+lift),w*.81f,h*.77f);
            paint.setColor(0xff093747);paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(h*.135f);paint.setTypeface(Typeface.DEFAULT_BOLD);
            g.drawText(water?state.glasses+" / 8":state.remaining(),w*.5f,h*.91f,paint);
        }
        if(moving)postInvalidateOnAnimation();
    }
}
