package app.trackify.local;
import java.util.*;
/** Static geometry summary. Headings describe chords, never intersection instructions. */
class Preview {
    static class Leg {
        final int y,x;
        final double length,along;
        final String heading;
        Leg(int y,int x,int v,int u,double length,double along){
            this.y=y;this.x=x;this.length=length;this.along=along;
            double angle=bearing(y,x,v,u);
            heading=Graph.metres(y,x,v,u)<length*.5?"Curved section":
                new String[]{"North","Northeast","East","Southeast","South","Southwest","West","Northwest"}[(int)Math.floor((angle+382.5)/45)%8];
        }
        String label(){return String.format(Locale.US,"%s  •  %s\n%s from start",heading,distance(length),distance(along));}
    }
    static String distance(double m){
        return m>=1000?String.format(Locale.US,"%.2f km",m/1000):Math.round(m)+" m";
    }
    static double bearing(int y,int x,int v,int u){
        return Math.toDegrees(Math.atan2((u-x)*.0925,(v-y)*.1112));
    }
    static List<Leg> legs(Graph g,Graph.Walk w){
        List<Leg> list=new ArrayList<>();
        int y=w.start.y,x=w.start.x,py=y,px=x;
        double along=0,length=0;
        for(int i=0;i<=w.via.length;i++){
            int v=i<w.via.length?g.y[w.via[i]]:w.end.y;
            int u=i<w.via.length?g.x[w.via[i]]:w.end.x;
            double step=Graph.metres(py,px,v,u);
            if(step==0)continue;
            double bend=Math.abs(Math.IEEEremainder(bearing(y,x,py,px)-bearing(py,px,v,u),360));
            if(length>=250||(length>=25&&bend>=40)){
                list.add(new Leg(y,x,py,px,length,along));along+=length;
                y=py;x=px;length=0;
            }
            length+=step;py=v;px=u;
        }
        if(length>0)list.add(new Leg(y,x,py,px,length,along));
        return list;
    }
}
