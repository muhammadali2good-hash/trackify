package app.trackify.local;
import android.database.sqlite.*;
import android.content.*;
import java.time.*;
class Db extends SQLiteOpenHelper {
    Db(Context c){super(c,"local.db",null,1);}
    static String day(){return LocalDate.now().toString();}
    public void onCreate(SQLiteDatabase d){
        d.execSQL("CREATE TABLE path(day TEXT,time INTEGER,y INTEGER,x INTEGER,metres REAL,linked INTEGER)");
        d.execSQL("CREATE INDEX by_day ON path(day)");
        d.execSQL("CREATE TABLE pins(name TEXT,y INTEGER,x INTEGER)");
        d.execSQL("CREATE TABLE steps(day TEXT PRIMARY KEY,total INTEGER)");
    }
    public void onUpgrade(SQLiteDatabase d,int a,int b){}
    void steps(String day,int delta){
        getWritableDatabase().execSQL("INSERT OR REPLACE INTO steps VALUES (?,COALESCE((SELECT total FROM steps WHERE day=?),0)+?)",new Object[]{day,day,delta});
    }
}
