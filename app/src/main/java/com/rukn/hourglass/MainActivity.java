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
    private long duration=30*60_000L, remaining=duration, deadline=0, flipStart=0;
    private boolean running=false, finished=false;
    private TextView time, caption, mainButton;
    private Hourglass hourglass;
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
        hourglass=new Hourglass(this);hourglass.setContentDescription("ساعة رملية توضح الوقت المتبقي");root.addView(hourglass,new LinearLayout.LayoutParams(-1,0,1));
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
    private long currentRemaining(){if(!running)return remaining;return Math.max(0,deadline-SystemClock.elapsedRealtime());}
    private void setMinutes(int n){if(running){new AlertDialog.Builder(this).setTitle("تغيير المدة؟").setMessage("ستتوقف الدورة الحالية وتبدأ مدة جديدة.").setNegativeButton("إلغاء",null).setPositiveButton("تغيير",(d,w)->applyMinutes(n)).show();}else applyMinutes(n);}
    private void applyMinutes(int n){running=false;finished=false;duration=n*60_000L;remaining=duration;flipStart=0;update();}
    private void customTime(){EditText input=new EditText(this);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);input.setSingleLine(true);input.setHint("من 1 إلى 1440 دقيقة");new AlertDialog.Builder(this).setTitle("مدة مخصصة بالدقائق").setView(input).setNegativeButton("إلغاء",null).setPositiveButton("تأكيد",(d,w)->{try{int n=Integer.parseInt(input.getText().toString());if(n<1||n>1440)throw new NumberFormatException();setMinutes(n);}catch(NumberFormatException e){Toast.makeText(this,"أدخل عددًا من 1 إلى 1440",Toast.LENGTH_LONG).show();}}).show();}
    private void toggle(){if(running){remaining=currentRemaining();running=false;flipStart=0;}else{if(finished||remaining<=0){remaining=duration;finished=false;} long now=SystemClock.elapsedRealtime(); flipStart=now;deadline=now+remaining;running=true;}update();}
    private void reset(){running=false;finished=false;remaining=duration;flipStart=0;update();}
    private void update(){long ms=currentRemaining();if(running&&ms<=0){running=false;remaining=0;finished=true;flipStart=0;} long seconds=(ms+999)/1000;long h=seconds/3600,m=(seconds%3600)/60,s=seconds%60;time.setText(h>0?String.format(Locale.US,"%02d:%02d:%02d",h,m,s):String.format(Locale.US,"%02d:%02d",m,s));caption.setText(finished?"اكتمل الوقت":running?"دع الوقت يمضي بهدوء":remaining==duration?"اختر مدتك وابدأ": "متوقفة مؤقتًا");mainButton.setText(running?"إيقاف مؤقت":finished?"ابدأ من جديد":remaining==duration?"ابدأ":"استمرار");hourglass.invalidate();}
    @Override protected void onStart(){super.onStart();handler.post(tick);}
    @Override protected void onStop(){handler.removeCallbacks(tick);super.onStop();}
    @Override protected void onSaveInstanceState(Bundle out){out.putLong("duration",duration);out.putLong("remaining",currentRemaining());out.putLong("deadline",deadline);out.putBoolean("running",running);out.putBoolean("finished",finished);super.onSaveInstanceState(out);}

    private class Hourglass extends View {
        final Paint p=new Paint(3); final Random rand=new Random(58); final float[] offsets=new float[38];
        Hourglass(Context c){super(c);for(int i=0;i<offsets.length;i++)offsets[i]=rand.nextFloat();setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void fill(Path path,int color){p.reset();p.setAntiAlias(true);p.setColor(color);p.setStyle(Paint.Style.FILL);getCanvas().drawPath(path,p);}
        Canvas canvas; Canvas getCanvas(){return canvas;}
        // Approximate inner profile of the two glass chambers in local coordinates.
        float radiusAt(float y){float t=Math.min(1,Math.abs(y)/145f);return 91f*(float)Math.sqrt(t);}
        void drawGrain(Canvas c,float x,float y,float size,int shade){
            p.setShader(null);p.setColor(0x66402B18);c.drawCircle(x+.35f,y+.55f,size+0.25f,p);
            int[] tones={0xFFE9C88F,0xFFD5AC70,0xFFF1D6A5,0xFFC4975D};
            p.setColor(tones[shade%tones.length]);c.drawCircle(x,y,size,p);
            p.setColor(0xAFFFF5D7);c.drawCircle(x-size*.30f,y-size*.33f,size*.32f,p);
        }
        void drawSurfaceGrains(Canvas c,float radius,float y,boolean unused,int count){
            Random r=new Random(7331);
            for(int i=0;i<count;i++){
                double angle=r.nextDouble()*Math.PI*2;float radial=(float)Math.sqrt(r.nextDouble());
                float x=(float)Math.cos(angle)*radius*radial;
                float depth=(float)Math.sin(angle)*radius*radial;
                float funnel=(1-radial)*(1-radial)*Math.min(6,radius*.15f);
                drawGrain(c,x,y+depth*.13f+funnel,.65f+r.nextFloat()*.42f,i);
            }
        }
        void drawPileGrains(Canvas c,float peak,float shoulder,float amount){
            Random r=new Random(991);
            for(int i=0;i<320;i++){
                float y=peak+r.nextFloat()*(145-peak);float radius=radiusAt(y)*.94f;
                float x=(r.nextFloat()*2-1)*radius;
                // Only place grains below the mound's sloping surface.
                float slope=peak+(shoulder-peak)*Math.min(1,Math.abs(x)/Math.max(1,radius));
                if(y<slope)continue;
                drawGrain(c,x,y,.55f+r.nextFloat()*.55f,i);
            }
        }
        @Override protected void onDraw(Canvas c){super.onDraw(c);canvas=c;float w=getWidth(),h=getHeight(); if(w<2||h<2)return;float scale=Math.min(w/300f,h/390f);c.save();c.translate(w/2,h/2);c.scale(scale,scale);
            long now=SystemClock.elapsedRealtime();float turn=running&&flipStart>0?Math.min(1f,(now-flipStart)/720f):1f;float ease=turn*turn*(3-2*turn); if(turn<1){c.rotate(180f*(1-ease));postInvalidateOnAnimation();}
            p.reset();p.setAntiAlias(true);p.setShader(new RadialGradient(0,0,185,new int[]{0x4FCEAC71,0x101D2223,0x001D2223},null,Shader.TileMode.CLAMP));c.drawOval(-145,-170,145,170,p);p.setShader(null);
            Path upper=new Path();upper.moveTo(-91,-145);upper.cubicTo(-90,-93,-64,-40,0,0);upper.cubicTo(64,-40,90,-93,91,-145);upper.close();
            Path lower=new Path();lower.moveTo(0,0);lower.cubicTo(-64,40,-90,93,-91,145);lower.lineTo(91,145);lower.cubicTo(90,93,64,40,0,0);lower.close();
            p.setShader(new LinearGradient(-90,0,90,0,new int[]{0x4DB8D2D1,0x0BFFFFFF,0x1FFFFFFF,0x42A9C8CD},new float[]{0,.38f,.7f,1},Shader.TileMode.CLAMP));c.drawPath(upper,p);c.drawPath(lower,p);p.setShader(null);
            float fraction=duration>0?Math.min(1f,Math.max(0f,(float)currentRemaining()/duration)):0;
            // Sand bodies are clipped to the glass. Elliptical surfaces and individually
            // shaded particles create a depth projection without a 3D graphics engine.
            float topLevel=-3-142*fraction;
            float upperRadius=radiusAt(topLevel);
            if(fraction>0.0001f){
                c.save();c.clipPath(upper);
                Path body=new Path();body.moveTo(-110,topLevel);body.lineTo(110,topLevel);body.lineTo(110,2);body.lineTo(-110,2);body.close();
                p.setShader(new LinearGradient(-90,topLevel,90,topLevel,new int[]{0xFF78512D,0xFFE7C487,0xFFA97B47},null,Shader.TileMode.CLAMP));c.drawPath(body,p);p.setShader(null);
                // The upper surface has a shallow central funnel leading to the neck.
                p.setColor(0xFFE9CB95);c.drawOval(-upperRadius,topLevel-upperRadius*.13f,upperRadius,topLevel+upperRadius*.13f,p);
                p.setShader(new RadialGradient(0,topLevel+upperRadius*.08f,Math.max(1,upperRadius*.5f),new int[]{0xAA73502C,0x0073502C},null,Shader.TileMode.CLAMP));c.drawOval(-upperRadius,topLevel-upperRadius*.13f,upperRadius,topLevel+upperRadius*.13f,p);p.setShader(null);
                drawSurfaceGrains(c,upperRadius,topLevel,false,220);
                c.restore();
            }
            float accumulated=1-fraction;
            if(accumulated>0.0001f){
                c.save();c.clipPath(lower);
                // A conical mound: its summit rises gradually from the base to the neck.
                float peak=145-142*accumulated;
                float shoulder=145-108*accumulated;
                Path pile=new Path();pile.moveTo(-100,145);pile.lineTo(-100,shoulder);pile.quadTo(-45,shoulder,0,peak);pile.quadTo(45,shoulder,100,shoulder);pile.lineTo(100,145);pile.close();
                p.setShader(new LinearGradient(-90,peak,90,145,new int[]{0xFF7F5732,0xFFE8C58B,0xFF98703D},null,Shader.TileMode.CLAMP));c.drawPath(pile,p);p.setShader(null);
                drawPileGrains(c,peak,shoulder,accumulated);
                c.restore();
            }
            if(running&&fraction>0&&turn>=1){
                // Particles travel from the throat to the moving summit, never through glass.
                float peak=145-142*accumulated;
                c.save();c.clipPath(lower);
                p.setColor(0x75EBCB94);p.setStrokeWidth(.8f);c.drawLine(0,2,0,Math.max(2,peak),p);
                float fall=Math.max(1,peak-2);
                for(int i=0;i<38;i++){
                    float phase=(now/540f+offsets[i])%1f;
                    float y=2+fall*phase*phase;
                    float x=(float)Math.sin(i*12.3+phase*4)*(.6f+phase*1.4f);
                    drawGrain(c,x,y,1.05f+(i%3)*.17f,i);
                }
                c.restore();postInvalidateOnAnimation();
            }
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.2f);p.setColor(0xB8E5EEE9);p.setShadowLayer(5,0,0,0x5576A6A7);c.drawPath(upper,p);c.drawPath(lower,p);p.clearShadowLayer();p.setStyle(Paint.Style.FILL);
            p.setColor(0x55FFFFFF);c.drawRoundRect(-85,-138,-81,-105,3,3,p);c.drawRoundRect(81,107,84,136,2,2,p);
            p.setShader(new LinearGradient(0,-159,0,-139,new int[]{0xFF8D6D45,0xFFF1D398,0xFF8E6941},null,Shader.TileMode.CLAMP));c.drawRoundRect(-105,-158,105,-141,6,6,p);p.setShader(new LinearGradient(0,141,0,159,new int[]{0xFF8E6941,0xFFF1D398,0xFF80603C},null,Shader.TileMode.CLAMP));c.drawRoundRect(-105,141,105,158,6,6,p);p.setShader(null);c.restore();}
    }
}
