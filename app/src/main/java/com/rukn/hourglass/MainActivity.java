package com.rukn.hourglass;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.SystemClock;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {
    private static final int INK=Color.rgb(243,231,206), MUTED=Color.rgb(170,157,135), GOLD=Color.rgb(220,179,111);
    volatile long duration=30*60_000L, remaining=duration, deadline=0, flipStart=0;
    volatile boolean running=false, finished=false;
    private TextView time, caption, mainButton;
    private SandGlass3D hourglass;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable tick = new Runnable(){ public void run(){ update(); handler.postDelayed(this, 200); }};
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable bg(int color, float radius, int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius)); if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER); t.setFontFeatureSettings("tnum"); return t;}
    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(Color.rgb(17,22,25));getWindow().setNavigationBarColor(Color.rgb(17,22,25));
        if(state!=null){duration=state.getLong("duration",duration);remaining=state.getLong("remaining",duration);deadline=state.getLong("deadline");running=state.getBoolean("running");finished=state.getBoolean("finished");}
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER_HORIZONTAL);root.setPadding(dp(24),dp(12),dp(24),dp(18));root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Color.rgb(24,30,32),Color.rgb(15,19,22),Color.rgb(28,25,23)}));setContentView(root);
        TextView brand=label("رَ مْ ل",24,INK); brand.setTypeface(null,1);root.addView(brand,new LinearLayout.LayoutParams(-1,dp(40)));
        TextView sub=label("مساحة هادئة لوقتك",12,MUTED);root.addView(sub,new LinearLayout.LayoutParams(-1,dp(24)));
        hourglass=new SandGlass3D(this, this);hourglass.setContentDescription("ساعة رملية توضح الوقت المتبقي");root.addView(hourglass,new LinearLayout.LayoutParams(-1,0,1));
        time=label("",42,INK);time.setTypeface(android.graphics.Typeface.create("sans-serif-light",0));root.addView(time,new LinearLayout.LayoutParams(-1,dp(57)));
        caption=label("",13,MUTED);root.addView(caption,new LinearLayout.LayoutParams(-1,dp(30)));
        LinearLayout presets=new LinearLayout(this);presets.setGravity(Gravity.CENTER);presets.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);root.addView(presets,new LinearLayout.LayoutParams(-1,dp(50)));
        for(int minutes:new int[]{30,60,90}){TextView chip=label(minutes+" د",14,INK);chip.setBackground(bg(Color.rgb(39,43,42),20,Color.rgb(91,81,65)));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(68),dp(38));lp.setMargins(dp(4),0,dp(4),0);presets.addView(chip,lp);chip.setOnClickListener(v->setMinutes(minutes));}
        TextView custom=label("تخصيص",13,GOLD);custom.setBackground(bg(Color.rgb(39,43,42),20,Color.rgb(91,81,65)));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(dp(76),dp(38));cp.setMargins(dp(4),0,dp(4),0);presets.addView(custom,cp);custom.setOnClickListener(v->customTime());
        LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER);actions.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(56));ap.topMargin=dp(10);root.addView(actions,ap);
        TextView reset=label("إعادة",15,INK);reset.setBackground(bg(Color.rgb(42,43,40),16,Color.rgb(96,83,64)));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(dp(88),dp(50));rp.rightMargin=dp(10);actions.addView(reset,rp);reset.setOnClickListener(v->reset());
        mainButton=label("ابدأ",16,Color.rgb(35,27,19));mainButton.setTypeface(null,1);mainButton.setBackground(bg(GOLD,16,0));actions.addView(mainButton,new LinearLayout.LayoutParams(0,dp(50),1));mainButton.setOnClickListener(v->toggle());
        update();
    }
    long currentRemaining(){if(!running)return remaining;return Math.max(0,deadline-SystemClock.elapsedRealtime());}
    private void setMinutes(int n){if(running){new AlertDialog.Builder(this).setTitle("تغيير المدة؟").setMessage("ستتوقف الدورة الحالية وتبدأ مدة جديدة.").setNegativeButton("إلغاء",null).setPositiveButton("تغيير",(d,w)->applyMinutes(n)).show();}else applyMinutes(n);}
    private void applyMinutes(int n){running=false;finished=false;duration=n*60_000L;remaining=duration;flipStart=0;update();}
    private void customTime(){EditText input=new EditText(this);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);input.setSingleLine(true);input.setHint("من 1 إلى 1440 دقيقة");new AlertDialog.Builder(this).setTitle("مدة مخصصة بالدقائق").setView(input).setNegativeButton("إلغاء",null).setPositiveButton("تأكيد",(d,w)->{try{int n=Integer.parseInt(input.getText().toString());if(n<1||n>1440)throw new NumberFormatException();setMinutes(n);}catch(NumberFormatException e){Toast.makeText(this,"أدخل عددًا من 1 إلى 1440",Toast.LENGTH_LONG).show();}}).show();}
    private void toggle(){if(running){remaining=currentRemaining();running=false;flipStart=0;}else{if(finished||remaining<=0){remaining=duration;finished=false;} long now=SystemClock.elapsedRealtime(); flipStart=now;deadline=now+remaining;running=true;}update();}
    private void reset(){running=false;finished=false;remaining=duration;flipStart=0;update();}
    private void update(){long ms=currentRemaining();if(running&&ms<=0){running=false;remaining=0;finished=true;flipStart=0;} long seconds=(ms+999)/1000;long h=seconds/3600,m=(seconds%3600)/60,s=seconds%60;time.setText(h>0?String.format(Locale.US,"%02d:%02d:%02d",h,m,s):String.format(Locale.US,"%02d:%02d",m,s));caption.setText(finished?"اكتمل الوقت":running?"دع الوقت يمضي بهدوء":remaining==duration?"اختر مدتك وابدأ": "متوقفة مؤقتًا");mainButton.setText(running?"إيقاف مؤقت":finished?"ابدأ من جديد":remaining==duration?"ابدأ":"استمرار");}
    @Override protected void onStart(){super.onStart();hourglass.onResume();handler.post(tick);}
    @Override protected void onStop(){handler.removeCallbacks(tick);hourglass.onPause();super.onStop();}
    @Override protected void onSaveInstanceState(Bundle out){out.putLong("duration",duration);out.putLong("remaining",currentRemaining());out.putLong("deadline",deadline);out.putBoolean("running",running);out.putBoolean("finished",finished);super.onSaveInstanceState(out);}

}
