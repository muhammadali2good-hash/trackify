package app.trackify.local;
import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.database.*;
import android.location.*;
import android.content.*;
import java.util.*;
import java.util.concurrent.*;

public class Main extends Activity {
    static volatile Graph graph;
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    static final String fine="android.permission.ACCESS_FINE_LOCATION",notifyPerm="android.permission.POST_NOTIFICATIONS";
    Atlas map;Db db;Handler clock=new Handler(Looper.getMainLooper());
    TextView stats,state,record,routeInfo;
    String shown=Db.day();boolean today=true;
    int generation;
    boolean walking;
    long lastFix;
    String summary="";
    List<Preview.Leg> legs=Collections.emptyList();
    long revision=-1;String loaded="";
    int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    GradientDrawable glass(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),0x46ffffff);return d;
    }
    LinearLayout panel(boolean row){
        LinearLayout v=new LinearLayout(this);v.setOrientation(row?0:1);v.setGravity(Gravity.CENTER);
        v.setPadding(dp(6),dp(6),dp(6),dp(6));v.setBackground(glass(0xeafffff9,26));v.setElevation(dp(5));return v;
    }
    TextView label(String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);
        t.setTypeface(Typeface.create("sans-serif-medium",0));return t;
    }
    TextView button(String name,Runnable run){
        TextView t=label(name,14,Color.WHITE);t.setBackground(glass(0xff171717,24));t.setMinHeight(dp(46));t.setPadding(dp(8),0,dp(8),0);
        t.setOnClickListener(v->{v.setScaleX(.92f);v.setScaleY(.92f);v.animate().scaleX(1).scaleY(1).setDuration(170);run.run();});
        return t;
    }
    TextView navButton(String name,int icon,Runnable run){
        TextView view=button(name,run);
        Bitmap bitmap=Bitmap.createBitmap(dp(22),dp(22),Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);canvas.scale(bitmap.getWidth()/24f,bitmap.getHeight()/24f);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.8f);
        paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(0xffffea84);
        Path path=new Path();
        if(icon==0){
            canvas.drawCircle(12,12,9,paint);
            path.moveTo(16,8);path.lineTo(10,10);path.lineTo(8,16);path.lineTo(14,14);path.close();
        }else if(icon==1){
            path.moveTo(12,21);path.cubicTo(-12,-2,36,-2,12,21);canvas.drawCircle(12,10,2.5f,paint);
        }else{
            canvas.drawLine(5,18,5,12,paint);canvas.drawLine(12,18,12,5,paint);canvas.drawLine(19,18,19,9,paint);
        }
        canvas.drawPath(path,paint);view.setCompoundDrawablesWithIntrinsicBounds(null,new BitmapDrawable(getResources(),bitmap),null,null);
        view.setPadding(dp(4),dp(7),dp(4),dp(7));view.setCompoundDrawablePadding(dp(2));return view;
    }
    void add(LinearLayout l,View v){LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-2,1);params.setMargins(dp(2),0,dp(2),0);l.addView(v,params);}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void choose(String title,String[] items,java.util.function.IntConsumer tap){
        new AlertDialog.Builder(this).setTitle(title).setItems(items,(d,i)->tap.accept(i)).setNegativeButton("Close",null).show();
    }
    public void onCreate(Bundle b){
        super.onCreate(b);db=new Db(this);map=new Atlas(this);
        getWindow().setStatusBarColor(0xfffff6bf);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xfffff6bf);
        root.setPadding(dp(12),dp(12),dp(12),dp(12));
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(12),dp(12)+i.getSystemWindowInsetTop(),dp(10),dp(12)+i.getSystemWindowInsetBottom());return i;});
        LinearLayout header=panel(true);header.setElevation(0);header.setBackground(null);
        add(header,label("Trackify",25,Color.BLACK));
        record=button("Start tracking",this::toggle);add(header,record);root.addView(header);
        stats=label("",19,Color.BLACK);root.addView(stats);
        state=label("",13,0xff565650);state.setPadding(0,dp(4),0,dp(10));root.addView(state);
        FrameLayout frame=new FrameLayout(this);frame.setBackground(glass(Color.WHITE,28));frame.setClipToOutline(true);frame.addView(map);
        LinearLayout controls=panel(false);
        for(TextView t:new TextView[]{button("+",()->zoom(2)),button("−",()->zoom(.5f)),button("◎",this::locate)}){
            controls.addView(t,new LinearLayout.LayoutParams(dp(46),dp(48)));
        }
        FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(-2,-2,Gravity.RIGHT|Gravity.CENTER_VERTICAL);cp.rightMargin=dp(10);frame.addView(controls,cp);
        routeInfo=label("Opening offline map…",13,Color.BLACK);routeInfo.setBackground(glass(0xedffffff,16));routeInfo.setPadding(dp(10),dp(8),dp(10),dp(8));
        routeInfo.setOnClickListener(v->routeMenu());
        FrameLayout.LayoutParams rp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);rp.topMargin=dp(10);frame.addView(routeInfo,rp);
        TextView credit=label("© OpenStreetMap contributors  •  ODbL",11,Color.BLACK);credit.setBackgroundColor(0xeaffffff);
        credit.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Map data © OpenStreetMap contributors. Open Database License 1.0.\nwww.openstreetmap.org/copyright\nDatabase in assets/region.bin. Routes are estimates. Check access locally.").show());
        frame.addView(credit,new FrameLayout.LayoutParams(-1,dp(26),Gravity.BOTTOM));
        root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=panel(true);add(nav,navButton("Explore",0,this::explore));add(nav,navButton("My pins",1,this::pins));add(nav,navButton("Insights",2,this::insights));
        LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=dp(12);root.addView(nav,np);setContentView(root);
        nav.setTranslationY(dp(20));nav.setAlpha(0);nav.animate().translationY(0).alpha(1).setDuration(360);
        worker.execute(()->{
            try{
                if(graph==null)graph=new Graph(getAssets().open("region.bin"));
                runOnUiThread(()->{if(isDestroyed())return;
                    map.g=graph;map.invalidate();
                    if(b!=null&&b.getIntArray("start")!=null){
                        start(b.getIntArray("start"));
                        if(b.getIntArray("dest")!=null)route(b.getIntArray("dest"),b.getBoolean("foot"));
                    }else if(map.start==null)routeInfo.setText("Tap map to pin or route");});
            }catch(Exception|OutOfMemoryError e){runOnUiThread(()->routeInfo.setText("Offline map unavailable"));}
        });
    }
    protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putIntArray("start",map.start);out.putIntArray("dest",map.dest);out.putBoolean("foot",walking);
    }
    void zoom(float f){map.magnify(f,map.getWidth()/2,map.getHeight()/2);}
    void locate(){
        if(map.trail.isEmpty()){toast("No recorded fix for this day");return;}
        int[] p=map.trail.get(map.trail.size()-1);map.focus(p[0],p[1]);
    }
    void toggle(){
        if(Tracker.active){stopService(new Intent(this,Tracker.class));return;}
        new AlertDialog.Builder(this).setTitle("Start tracking?").setMessage("Trackify saves precise GPS fixes about every 10 seconds and available steps on this phone, even with the screen off. This uses battery. Stop here or in the notification. Motion permission is optional.")
        .setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,i)->{
            ArrayList<String> ps=new ArrayList<>();
            if(checkSelfPermission(fine)!=0){ps.add("android.permission.ACCESS_COARSE_LOCATION");ps.add(fine);}
            if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(notifyPerm)!=0)ps.add(notifyPerm);
            if(Build.VERSION.SDK_INT>=29&&checkSelfPermission("android.permission.ACTIVITY_RECOGNITION")!=0)ps.add("android.permission.ACTIVITY_RECOGNITION");
            if(ps.isEmpty())begin();else requestPermissions(ps.toArray(new String[0]),1);
        }).show();
    }
    public void onRequestPermissionsResult(int code,String[] p,int[] result){if(code==1&&result.length>0)begin();}
    void begin(){
        if(checkSelfPermission(fine)!=0||!getSystemService(NotificationManager.class).areNotificationsEnabled()){toast("Allow precise location and notifications in app settings to start.");return;}
        if(!getSystemService(LocationManager.class).isProviderEnabled("gps")){toast("Enable GPS first");return;}
        today=true;startForegroundService(new Intent(this,Tracker.class));
    }
    Cursor query(String sql,String... args){return db.getReadableDatabase().rawQuery(sql,args);}
    Runnable tick=new Runnable(){public void run(){refresh();clock.postDelayed(this,2000);}};
    protected void onResume(){super.onResume();tick.run();}
    protected void onPause(){clock.removeCallbacks(tick);super.onPause();}
    protected void onDestroy(){generation++;db.close();super.onDestroy();}
    void refresh(){
        if(today)shown=Db.day();
        record.setText(Tracker.active?"Stop tracking":"Start tracking");
        state.setText((today?"Today":shown)+"   /   "+Tracker.status+(Tracker.active&&!Tracker.steps?" • Steps unavailable":""));
        if(revision==Tracker.revision&&loaded.equals(shown))return;
        revision=Tracker.revision;loaded=shown;
        int steps=0;double distance=0;
        try(Cursor c=query("SELECT total FROM steps WHERE day=?",shown)){if(c.moveToFirst())steps=c.getInt(0);}
        int old=map.trail.size();map.trail.clear();
        try(Cursor c=query("SELECT y,x,linked,metres,time FROM path WHERE day=? ORDER BY rowid",shown)){
            while(c.moveToNext()){map.trail.add(new int[]{c.getInt(0),c.getInt(1),c.getInt(2)});distance+=c.getDouble(3);lastFix=c.getLong(4);}
        }
        map.pins.clear();
        try(Cursor c=query("SELECT y,x FROM pins")){while(c.moveToNext())map.pins.add(new int[]{c.getInt(0),c.getInt(1)});}
        stats.setText(String.format(Locale.US,"%.2f km    •    %,d steps",distance/1000,steps));
        if(old==0&&!map.trail.isEmpty()&&map.start==null)locate();
        map.invalidate();
    }
    void insights(){
        ArrayList<String> rows=new ArrayList<>(),days=new ArrayList<>();
        try(Cursor c=query("SELECT day, (SELECT sum(metres) FROM path p WHERE p.day=d.day),(SELECT total FROM steps s WHERE s.day=d.day),(SELECT count(*) FROM path p WHERE p.day=d.day) FROM (SELECT day FROM path UNION SELECT day FROM steps UNION SELECT ?) d ORDER BY day DESC",Db.day())){
            while(c.moveToNext()){
                days.add(c.getString(0));rows.add(String.format(Locale.US,"%s\n%.2f km  •  %d steps  •  %d fixes",c.getString(0),c.getDouble(1)/1000,c.getInt(2),c.getInt(3)));
            }
        }
        choose("Daily activity",rows.toArray(new String[0]),i->{shown=days.get(i);today=shown.equals(Db.day());clearRoute();refresh();if(map.trail.isEmpty())toast("No fixes for this day");else map.fitTrail();});
    }
    void explore(){
        String[] names={"Rawalpindi","Islamabad","Taxila","Wah","Wah Cantt","Search offline places"};
        int[][] centers={{33598000,73047000},{33694000,73064000},{33741621,72819073},{33798202,72695330},{33772000,72751000}};
        choose("Explore",names,i->{
            if(i<5){map.focus(centers[i][0],centers[i][1]);return;}
            if(map.g==null)return;
            input("Search places",s->{
                ArrayList<String> results=new ArrayList<>();ArrayList<Integer> ids=new ArrayList<>();
                for(int j=0;j<graph.names.length&&ids.size()<60;j++)if(graph.names[j].toLowerCase(Locale.ROOT).contains(s.toLowerCase(Locale.ROOT))){ids.add(j);results.add(graph.names[j]);}
                if(ids.isEmpty()){toast("No offline matches");return;}
                choose("Matches",results.toArray(new String[0]),k->{int j=ids.get(k);map.focus(graph.py[j],graph.px[j]);pick(graph.py[j],graph.px[j]);});
            });
        });
    }
    void input(String title,java.util.function.Consumer<String> action){
        EditText t=new EditText(this);t.setSingleLine();
        new AlertDialog.Builder(this).setTitle(title).setView(t).setPositiveButton("OK",(d,i)->{
            String s=t.getText().toString().trim();if(!s.isEmpty())action.accept(s);
        }).setNegativeButton("Cancel",null).show();
    }
    void pins(){
        ArrayList<String> names=new ArrayList<>();ArrayList<int[]> coords=new ArrayList<>();
        try(Cursor c=query("SELECT name,y,x,rowid FROM pins ORDER BY rowid DESC")){
            while(c.moveToNext()){names.add(c.getString(0));coords.add(new int[]{c.getInt(1),c.getInt(2),c.getInt(3)});}
        }
        if(names.isEmpty()){toast("Tap the map to save a pin");return;}
        choose("My pins",names.toArray(new String[0]),i->{
            int[] p=coords.get(i);map.focus(p[0],p[1]);
            choose(names.get(i),new String[]{"Show on map","Set start","Route here • Walking preview","Measure road distance","Delete pin"},k->{
                if(k==1)selectedStart(p);if(k==2||k==3)route(p,k==2);
                if(k==4){db.getWritableDatabase().delete("pins","rowid=?",new String[]{""+p[2]});revision=-1;refresh();}
            });
        });
    }
    void pick(int y,int x){
        int[] p={y,x};
        choose(String.format(Locale.US,"%.5f, %.5f",y/1e6,x/1e6),new String[]{"Save pin","Set start","Route here • Walking preview","Measure road distance","Clear route"},i->{
            if(i==0)input("Name this pin",s->{db.getWritableDatabase().execSQL("INSERT INTO pins VALUES(?,?,?)",new Object[]{s,y,x});revision=-1;refresh();});
            if(i==1)selectedStart(p);if(i==2||i==3)route(p,i==2);if(i==4)clearRoute();
        });
    }
    void clearRoute(){
        generation++;pending=null;routeInfo.setTextColor(Color.BLACK);map.start=map.dest=map.highlight=null;map.route=null;
        legs=Collections.emptyList();map.invalidate();routeInfo.setText("Tap map to pin or route");
    }
    void start(int[] p){clearRoute();map.start=p;routeInfo.setText("Choose destination  •  Options");}
    void routeMenu(){
        if(map.start==null){explore();return;}
        if(map.dest==null){
            choose("Choose destination",new String[]{"Show start","Search places","My pins","Clear route"},i->{
                if(i==0)map.focus(map.start[0],map.start[1]);
                if(i==1)explore();if(i==2)pins();if(i==3)clearRoute();
            });return;
        }
        if(map.route==null){
            choose("Route options",new String[]{"Show start","Show destination","Change destination","Clear route"},i->{
                if(i==0)map.focus(map.start[0],map.start[1]);
                if(i==1)map.focus(map.dest[0],map.dest[1]);
                if(i==2)start(map.start);if(i==3)clearRoute();
            });return;
        }
        String[] rows=new String[legs.size()+2];
        rows[0]="Start gap  •  "+Preview.distance(map.route.start.offset);
        for(int i=0;i<legs.size();i++)rows[i+1]=(i+1)+".  "+legs.get(i).label();
        rows[rows.length-1]="Destination gap  •  "+Preview.distance(map.route.end.offset);
        TextView heading=label(summary+"\nMap shape only. Gaps excluded.",15,Color.BLACK);
        heading.setPadding(dp(10),dp(18),dp(10),dp(6));
        new AlertDialog.Builder(this).setCustomTitle(heading)
            .setItems(rows,(d,i)->{
                if(i==0)map.highlight=map.start;
                else if(i==rows.length-1)map.highlight=map.dest;
                else {Preview.Leg leg=legs.get(i-1);map.highlight=new int[]{leg.y,leg.x};}
                map.focus(map.highlight[0],map.highlight[1]);
            }).setNegativeButton("Clear", (d,i)->clearRoute())
            .setNeutralButton("Recenter",(d,i)->{map.highlight=null;map.fit();})
            .setPositiveButton("Edit",(d,i)->editRoute()).show();
    }
    void editRoute(){
        choose("Edit preview",new String[]{"Swap endpoints","Change start","Change destination",
              walking?"Measure road distance":"Walking preview","Show start","Show destination"},i->{
            int[] s=map.start,t=map.dest;
            if(i==0){start(t);route(s,walking);}
            if(i==1){clearRoute();pending=t;routeInfo.setText("Tap map • Set start");}
            if(i==2)start(s);
            if(i==3)route(t,!walking);
            if(i==4)map.focus(s[0],s[1]);
            if(i==5)map.focus(t[0],t[1]);
        });
    }
    int[] pending;
    void selectedStart(int[] p){
        int[] end=pending;start(p);if(end!=null)route(end,walking);
    }
    void route(int[] p,boolean foot){
        if(map.g==null){toast("Map unavailable");return;}
        if(map.start==null){
            if(map.trail.isEmpty()){toast("Set a start point first");return;}
            int[] fix=map.trail.get(map.trail.size()-1);
            String stamp=android.text.format.DateFormat.format("dd MMM yyyy, HH:mm",lastFix).toString();
            new AlertDialog.Builder(this).setTitle("Use a recorded start?")
                .setMessage("Last saved fix on "+stamp+". Your position may have changed.")
                .setPositiveButton("Use saved fix",(d,i)->{start(fix);route(p,foot);})
                .setNegativeButton("Cancel",null).show();return;
        }
        walking=foot;pending=map.highlight=null;
        int[] s=map.start;int token=++generation;map.dest=p;map.route=null;map.invalidate();
        summary="Finding path…";routeInfo.setText(summary);
        worker.execute(()->{
            Graph.Walk path=graph.plan(s[0],s[1],p[0],p[1],foot);
            List<Preview.Leg> sections=path==null?Collections.emptyList():Preview.legs(graph,path);
            String message;
            if(path==null){
                boolean outside=graph.matches(s[0],s[1],foot).isEmpty()||graph.matches(p[0],p[1],foot).isEmpty();
                message=outside?"No eligible segment within 500 m":foot?"No connected walking route":"No connected road measurement";
                message+="\nTry another point • Options";
            }else{
                boolean detour=path.length>Math.max(2000,4*Graph.metres(s[0],s[1],p[0],p[1]));
                String warning=detour?"Long detour":Math.max(path.start.offset,path.end.offset)>100?"Large gap":foot?"Check access":"No navigation";
                message=String.format(Locale.US,"%s • %s • Steps\n%s • Gaps %d m / %d m",
                    foot?"Walk preview":"Road distance",Preview.distance(path.length),warning,Math.round(path.start.offset),Math.round(path.end.offset));
            }
            String text=message;
            runOnUiThread(()->{if(token==generation){
                legs=sections;map.route=path;if(path!=null)map.fit();summary=text;
                routeInfo.setTextColor(path==null||text.contains("Long detour")||text.contains("Large gap")?0xff873c13:Color.BLACK);
                routeInfo.setText(text);
            }});
        });
    }
}
