package studio.jellico.pocket;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.text.SimpleDateFormat;
import java.util.*;

public class Widgets extends AppWidgetProvider {
    public static class Clock extends Widgets {}
    public static class Focus extends Widgets {}
    public static class Water extends Widgets {}

    static final Class<?>[] TYPES = {Clock.class, Focus.class, Water.class};
    static final int[][] LAYOUTS = {{R.layout.clock,R.layout.focus,R.layout.water},
        {R.layout.clock_clear,R.layout.focus_clear,R.layout.water_clear}};
    static final int[] KEYS = {R.id.d0,R.id.d1,R.id.d2,R.id.d3};
    static final int[] DIGITS = {R.drawable.touch_digit0,R.drawable.touch_digit1,R.drawable.touch_digit2,R.drawable.touch_digit3,R.drawable.touch_digit4,R.drawable.touch_digit5,R.drawable.touch_digit6,R.drawable.touch_digit7,R.drawable.touch_digit8,R.drawable.touch_digit9};
    static final int[] STILL = {R.drawable.digit0,R.drawable.digit1,R.drawable.digit2,R.drawable.digit3,R.drawable.digit4,R.drawable.digit5,R.drawable.digit6,R.drawable.digit7,R.drawable.digit8,R.drawable.digit9};

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("jelly",Context.MODE_PRIVATE);
    }

    static State read(Context c) {
        SharedPreferences p = prefs(c);
        State s = new State();
        s.clear = p.getBoolean("clear",false);
        s.military = p.getBoolean("military",true);
        s.glasses = p.getInt("glasses",0);
        s.day = p.getString("day","");
        s.end = p.getLong("end",0);
        s.dateUntil = p.getLong("dateUntil",0);
        s.seconds = p.getInt("seconds",1500);
        s.advance(System.currentTimeMillis(), LocalDate.now().toString());
        return s;
    }

    static State dispatch(Context c,String action) {
        State s = read(c);
        s.handle(action,System.currentTimeMillis(),LocalDate.now().toString());
        prefs(c).edit().putBoolean("clear",s.clear).putBoolean("military",s.military)
            .putInt("glasses",s.glasses).putString("day",s.day).putLong("end",s.end)
            .putLong("dateUntil",s.dateUntil).putInt("seconds",s.seconds).apply();
        update(c, action.equals("minute") || action.equals("date") || action.equals("format"));
        return s;
    }

    static PendingIntent tap(Context c,String op) {
        return PendingIntent.getBroadcast(c,0,new Intent(c,Actions.class).setAction(op),
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static boolean precise(Context c) {
        return Build.VERSION.SDK_INT < 31 || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    static boolean minute(Context c,boolean installed) {
        AlarmManager alarm = c.getSystemService(AlarmManager.class);
        PendingIntent next = tap(c,"minute");
        if (!installed || !precise(c)) {
            alarm.cancel(next);
            return false;
        }
        try {
            long time = (System.currentTimeMillis()/60000+1)*60000+100;
            alarm.setExact(AlarmManager.RTC,time,next);
            return true;
        } catch (SecurityException revoked) {
            return false;
        }
    }

    static void clock(Context c,RemoteViews v,State s,boolean live) {
        v.setViewVisibility(R.id.plain,live?View.GONE:View.VISIBLE);
        v.setViewVisibility(R.id.digits,live?View.VISIBLE:View.GONE);
        PendingIntent pop = PendingIntent.getActivity(c,1,new Intent(c,Pop.class),PendingIntent.FLAG_IMMUTABLE);
        if (live) {
            String digits = s.digits(System.currentTimeMillis());
            for (int j=0;j<4;j++) {
                v.setImageViewResource(KEYS[j],DIGITS[digits.charAt(j)-'0']);
                v.setOnClickPendingIntent(KEYS[j],tap(c,j<2?"format":"date"));
                v.setContentDescription(KEYS[j],(j<2?"Switch hours ":"Show date ")+digits.charAt(j));
            }
            v.setOnClickPendingIntent(R.id.d4,pop);
            v.setContentDescription(R.id.d4,"Stretch clock");
        } else {
            String fmt = s.military?"HH:mm":"h:mm a";
            v.setCharSequence(R.id.time,"setFormat12Hour",fmt);
            v.setCharSequence(R.id.time,"setFormat24Hour",fmt);
            v.setOnClickPendingIntent(R.id.time,tap(c,"format"));
            v.setOnClickPendingIntent(R.id.orb,pop);
            v.setContentDescription(R.id.orb,"Stretch clock");
        }
    }

    static Bitmap badge(Context c,boolean water,int n,String time) {
        Bitmap b = Bitmap.createBitmap(360,70,Bitmap.Config.ARGB_8888);
        Canvas g = new Canvas(b);
        Paint p = new Paint(3);
        if (water) {
            for (int j=0;j<8;j++) {
                int x=33+42*j;
                p.setShader(new RadialGradient(x-4,29,22,new int[]{Color.WHITE,0xff6cd9ff,0xff057dde,0xff72dcff},null,Shader.TileMode.CLAMP));
                p.setAlpha(j<n?255:115);
                g.drawCircle(x,35,j<n?18:10,p);
            }
        } else {
            for (int j=0;j<5;j++) {
                if (j==2) {
                    p.setColor(0xffe60250);
                    g.drawCircle(180,25,6,p);
                    g.drawCircle(180,45,6,p);
                    continue;
                }
                int x = j<2?60+j*52:197+(j-3)*52;
                Drawable d = c.getDrawable(STILL[time.charAt(j)-'0']);
                d.setBounds(x,1,x+52,69);
                d.draw(g);
            }
        }
        return b;
    }

    static Bitmap wave(int glasses,float phase) {
        Bitmap b=Bitmap.createBitmap(192,192,Bitmap.Config.ARGB_8888);
        Canvas g=new Canvas(b);
        Paint p=new Paint(3);
        Path clip=new Path();
        clip.addRoundRect(new RectF(0,0,192,192),36,36,Path.Direction.CW);
        g.clipPath(clip);
        int y=174-glasses*18;
        for(int layer=0;layer<2;layer++){
            Path path=new Path();
            path.moveTo(0,192);
            for(int x=0;x<=192;x+=2){
                double u=x/192.,r=Math.abs(u-.5)-.78*phase;
                double impulse=18*Math.exp(-r*r*94-3*phase)*Math.cos(22*r);
                path.lineTo(x,(float)(y+3*Math.sin(6.28*u+glasses*.5+layer*.5)-impulse+layer*3));
            }
            path.lineTo(192,192);path.close();
            p.setShader(new LinearGradient(0,y-4,0,y+80,layer==0?0xccf0ffff:0xff30affb,0xff89ddff,Shader.TileMode.CLAMP));
            g.drawPath(path,p);
        }
        return b;
    }

    static void tile(Context c,RemoteViews v,State s,boolean water) {
        String time=s.end>0?new SimpleDateFormat("HH:mm",Locale.US).format(new Date(s.end)):s.remaining();
        String text=water?s.glasses+" / 8   "+(s.glasses>=8?"✓":"+"):s.end>0?"Ends "+time:"▶  "+time;
        v.setViewVisibility(R.id.wave,water&&!s.clear?View.VISIBLE:View.GONE);
        v.setViewVisibility(R.id.badge,s.clear?View.VISIBLE:View.GONE);
        v.setViewVisibility(R.id.undo,s.clear?View.GONE:View.VISIBLE);
        v.setViewVisibility(R.id.value,s.clear?View.GONE:View.VISIBLE);
        if(s.clear)v.setImageViewBitmap(R.id.badge,badge(c,water,s.glasses,time));
        else if(water)v.setImageViewBitmap(R.id.wave,wave(s.glasses,1));
        v.setTextViewText(R.id.value,text);
        for(int id:new int[]{R.id.root,R.id.hero,R.id.value})
            v.setOnClickPendingIntent(id,tap(c,water?"add":"toggle"));
        for(int id:new int[]{R.id.undo,R.id.badge}){
            v.setOnClickPendingIntent(id,tap(c,water?"undo":"reset"));
            v.setContentDescription(id,water?"Undo glass":"Reset focus");
        }
        v.setContentDescription(R.id.hero,water?"Add glass "+s.glasses:s.end>0?"Pause focus":"Start focus");
    }

    static void update(Context c,boolean clockOnly) {
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        State s=read(c);
        for(int i=0;i<(clockOnly?1:3);i++){
            int[] ids=m.getAppWidgetIds(new ComponentName(c,TYPES[i]));
            boolean live=i==0&&minute(c,ids.length>0);
            if(ids.length==0)continue;
            RemoteViews v=new RemoteViews(c.getPackageName(),LAYOUTS[s.clear?1:0][i]);
            if(i==0)clock(c,v,s,live);
            else tile(c,v,s,i==2);
            m.updateAppWidget(ids,v);
        }
        if(clockOnly)return;
        AlarmManager alarm=c.getSystemService(AlarmManager.class);
        if(s.end>0){
            PendingIntent finish=tap(c,"finish");
            try {
                if(precise(c)) alarm.setExact(AlarmManager.RTC,s.end,finish);
                else alarm.set(AlarmManager.RTC,s.end,finish);
            } catch(SecurityException revoked) {
                alarm.set(AlarmManager.RTC,s.end,finish);
            }
        } else alarm.cancel(tap(c,"finish"));
        if(m.getAppWidgetIds(new ComponentName(c,Water.class)).length>0){
            long midnight=LocalDate.now().plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
            alarm.set(AlarmManager.RTC,midnight,tap(c,"day"));
        }
    }

    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){update(c,false);}
    @Override public void onDisabled(Context c){
        if(this instanceof Clock)minute(c,false);
        if(this instanceof Focus)c.getSystemService(AlarmManager.class).cancel(tap(c,"finish"));
        if(this instanceof Water)c.getSystemService(AlarmManager.class).cancel(tap(c,"day"));
    }
}
