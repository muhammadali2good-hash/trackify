package app.trackify.local;
import android.app.*;
import android.content.*;
import android.location.*;
import android.hardware.*;
import android.os.*;
import android.widget.Toast;
public class Tracker extends Service implements LocationListener,SensorEventListener {
    static volatile long revision;
    static volatile boolean active,steps;
    static volatile String status="Tracking off";
    LocationManager lm;SensorManager sm;Db db;
    long last=-1;int y,x,count=-1;String day="";
    public IBinder onBind(Intent i){return null;}
    public int onStartCommand(Intent i,int flags,int id){
        if(i==null||"stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
        if(active)return START_NOT_STICKY;
        db=new Db(this);
        lm=getSystemService(LocationManager.class);sm=getSystemService(SensorManager.class);
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("walk","Active tracking",NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Tracker.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
        try{
            if(!nm.areNotificationsEnabled()||nm.getNotificationChannel("walk").getImportance()==0)throw new SecurityException();
            startForeground(9,new Notification.Builder(this,"walk").setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("Trackify • Tracking on").setContentText("Saving location on this phone")
                .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE))
                .setOngoing(true).addAction(android.R.drawable.ic_delete,"Stop",stop).build());
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,10000,0,this);
            active=true;status="Waiting for GPS";
            Sensor s=sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            if(s!=null&&(Build.VERSION.SDK_INT<29||checkSelfPermission("android.permission.ACTIVITY_RECOGNITION")==0))
                steps=sm.registerListener(this,s,SensorManager.SENSOR_DELAY_NORMAL);
        }catch(RuntimeException ex){Toast.makeText(this,"Check GPS and notification permissions",Toast.LENGTH_LONG).show();stopSelf();}
        return START_NOT_STICKY;
    }
    public void onLocationChanged(Location l){
        long t=l.getElapsedRealtimeNanos()/1000000;
        if(!active||!l.hasAccuracy()||SystemClock.elapsedRealtime()-t>15000||!Stats.sample(last,t,l.getAccuracy()))return;
        String today=Db.day();
        int v=(int)Math.round(l.getLatitude()*1e6),u=(int)Math.round(l.getLongitude()*1e6);
        boolean link=last>=0&&Stats.link(last,t,day,today)&&Stats.plausible(Graph.metres(y,x,v,u),t-last);
        db.getWritableDatabase().execSQL("INSERT INTO path VALUES(?,?,?,?,?,?)",new Object[]{today,System.currentTimeMillis(),v,u,link?Graph.metres(y,x,v,u):0,link?1:0});
        revision++;day=today;last=t;y=v;x=u;status="Recording • "+Math.round(l.getAccuracy())+" m accuracy";
    }
    public void onSensorChanged(SensorEvent e){
        if(!active)return;
        int n=(int)e.values[0];db.steps(Db.day(),Stats.delta(count,n));count=n;revision++;
    }
    public void onAccuracyChanged(Sensor s,int a){}
    public void onProviderDisabled(String s){stopSelf();}
    public void onProviderEnabled(String s){}
    public void onStatusChanged(String s,int i,Bundle b){}
    public void onDestroy(){
        active=steps=false;status="Tracking off";
        if(lm!=null)lm.removeUpdates(this);
        if(sm!=null)sm.unregisterListener(this);
        if(db!=null)db.close();
        stopForeground(true);super.onDestroy();
    }
}
