package studio.jellico.pocket;

import android.content.*;
import android.os.*;

public class Actions extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent intent) {
        String op=intent.getAction();
        if(op==null)return;
        Widgets.dispatch(c,op);
        if(op.equals("date")){
            PendingResult pending=goAsync();
            new Handler(Looper.getMainLooper()).postDelayed(()->{
                try { Widgets.update(c,true); } finally { pending.finish(); }
            },3600);
        }
    }
}
