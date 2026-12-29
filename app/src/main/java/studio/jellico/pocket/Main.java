package studio.jellico.pocket;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;

public class Main extends Activity {
    final JellyView[] views=new JellyView[3];
    final Handler handler=new Handler(Looper.getMainLooper());
    Button clear,grant;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    final Runnable refresh=new Runnable(){
        public void run(){
            State s=Widgets.read(Main.this);
            for(JellyView v:views)v.sync(s);
            clear.setText(s.clear?"Restore backgrounds":"Jelly only");
            grant.setVisibility(Widgets.precise(Main.this)?View.GONE:View.VISIBLE);
            handler.removeCallbacks(this);
            handler.postDelayed(this,1000);
        }
    };
    void action(String op){Widgets.dispatch(this,op);refresh.run();}
    Button button(LinearLayout row,String title,Runnable onTap){
        Button b=new Button(this);
        b.setText(title);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(0xff282520);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(5),0,dp(5),0);
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(26));
        pill.setColor(title.equals("Clock")?0xffffdae6:title.equals("Water")?0xffccecff:
            title.equals("Focus")?0xffc3f4df:0xffeeeae3);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x22111111),pill,null));
        b.setStateListAnimator(null);
        b.setOnClickListener(v->onTap.run());
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,dp(47),1);
        params.setMargins(dp(4),dp(4),dp(4),dp(4));
        row.addView(b,params);
        return b;
    }
    LinearLayout row(LinearLayout root){
        LinearLayout l=new LinearLayout(this);
        root.addView(l,new LinearLayout.LayoutParams(-1,-2));
        return l;
    }
    void copy(LinearLayout l,String label,int size){
        TextView t=new TextView(this);t.setText(label);t.setTextColor(0xff302925);
        t.setTextSize(size);t.setPadding(dp(6),dp(12),dp(6),dp(14));
        if(size>18)t.setTypeface(Typeface.DEFAULT_BOLD);
        l.addView(t);
    }
    void pin(int i){
        AppWidgetManager am=AppWidgetManager.getInstance(this);
        if(!am.isRequestPinAppWidgetSupported()||!am.requestPinAppWidget(new ComponentName(this,Widgets.TYPES[i]),null,null))
            Toast.makeText(this,"Long press the home screen and choose Widgets → "+getString(R.string.app_name),Toast.LENGTH_LONG).show();
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xfffaf8f3);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14),dp(32),dp(14),dp(44));
        scroll.addView(root);setContentView(scroll);
        copy(root,"Jelly Widgets",28);
        LinearLayout clock=row(root),pair=row(root);
        int width=Math.min(getResources().getDisplayMetrics().widthPixels,dp(520));
        for(int j=0;j<3;j++){
            final int i=j;
            JellyView v=views[i]=new JellyView(this,i);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,(int)(width*.4),1);
            lp.setMargins(dp(4),dp(4),dp(4),dp(4));
            (i==0?clock:pair).addView(v,lp);
            v.setOnClickListener(z->action(i==0?"format":i==1?"toggle":"add"));
        }
        LinearLayout controls=row(root);
        button(controls,"Reset focus",()->action("reset"));
        button(controls,"Undo glass",()->action("undo"));
        clear=button(row(root),"Jelly only",()->action("clear"));
        copy(root,"Add to home screen",21);
        LinearLayout pins=row(root);
        button(pins,"Clock",()->pin(0));button(pins,"Focus",()->pin(1));button(pins,"Water",()->pin(2));
        grant=button(row(root),"Enable live jelly digits",()->{
            if(Build.VERSION.SDK_INT>=31)try{
                startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    android.net.Uri.parse("package:"+getPackageName())));
            }catch(ActivityNotFoundException e){Toast.makeText(this,"Open Alarms & reminders in Settings",Toast.LENGTH_LONG).show();}
        });
        copy(root,"On your home screen, tap the hours for 12/24 h or the minutes for the date. Tap the pink jelly to stretch the clock. Live digits use Alarms & reminders.",15);
        copy(root,"Tap the rocket to start or pause a 25-minute session. Tap the drop for a glass of water. In Jelly only, tap the small numbers to reset or the dots to undo.",15);
    }
    @Override protected void onResume(){super.onResume();Widgets.update(this,false);refresh.run();}
    @Override protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
}
