package studio.jellico.pocket;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;

public class Pop extends Activity {
    JellyView clock;
    final Runnable tick=new Runnable(){
        public void run(){clock.sync(Widgets.read(Pop.this));clock.postDelayed(this,1000);}
    };
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        setFinishOnTouchOutside(true);
        getWindow().setBackgroundDrawable(new ColorDrawable(0));
        getWindow().setDimAmount(.24f);
        clock=new JellyView(this,0);
        clock.setOnClickListener(v->clock.sync(Widgets.dispatch(this,"format")));
        setContentView(clock);
        int width=(int)(getResources().getDisplayMetrics().widthPixels*.94f);
        getWindow().setLayout(width,(int)(width*.45f));
    }
    @Override protected void onResume(){super.onResume();tick.run();}
    @Override protected void onPause(){clock.removeCallbacks(tick);super.onPause();}
}
