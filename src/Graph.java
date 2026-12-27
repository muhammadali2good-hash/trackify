package app.trackify.local;
import java.util.*;
import java.io.*;
import java.util.zip.*;

class Graph {
    static final int ROWS=50,COLS=74;
    int[] tiles=new int[ROWS*COLS+1],following;
    static int row(int y){return Math.min(ROWS-1,Math.max(0,(y-33420000)/10000));}
    static int col(int x){return Math.min(COLS-1,Math.max(0,(x-72560000)/10000));}
    
    int[] y,x,a,b,head,next,py,px;
    String[] names;
    boolean[] regional;
    byte[] kind;
    static double metres(int y,int x,int v,int u){
        return Math.hypot((v-y)*.1112,(u-x)*.0925);
    }
    Graph(InputStream stream)throws IOException{
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(stream,65536),65536))){
            int n=in.readInt(),m=in.readInt(),k=in.readInt();
            y=new int[n];x=new int[n];head=new int[n];Arrays.fill(head,-1);
            following=new int[m];Arrays.fill(tiles,-1);
            a=new int[m];b=new int[m];kind=new byte[m];next=new int[2*m];
            names=new String[k];py=new int[k];px=new int[k];
            for(int i=0;i<n;i++){y[i]=in.readInt();x[i]=in.readInt();}
            for(int i=0;i<m;i++){
                int s=a[i]=in.readInt(),t=b[i]=in.readInt();
                kind[i]=in.readByte();
                // Index short segments by origin. Check long crossings at every scale.
                int tile=Math.abs(x[s]-x[t])>10000||Math.abs(y[s]-y[t])>10000?0:1+row(y[s])*COLS+col(x[s]);
                following[i]=tiles[tile];tiles[tile]=i;
                next[2*i]=head[s];head[s]=2*i;
                next[2*i+1]=head[t];head[t]=2*i+1;
            }
            regional=regionalNodes();
            for(int i=0;i<k;i++){
                py[i]=in.readInt();px[i]=in.readInt();
                byte[] bytes=new byte[in.readUnsignedShort()];in.readFully(bytes);
                names[i]=new String(bytes,"UTF-8");
            }
        }
    }
    boolean[] regionalNodes(){
        int[] component=new int[x.length],queue=new int[x.length];
        int max=0,largest=0;
        for(int seed=0;seed<x.length;seed++)if(component[seed]==0){
            int n=1;queue[0]=seed;component[seed]=seed+1;
            for(int j=0;j<n;j++)for(int r=head[queue[j]];r!=-1;r=next[r]){
                if((kind[r/2]&128)!=0)continue;
                int v=r%2==0?b[r/2]:a[r/2];
                if(component[v]==0){component[v]=seed+1;queue[n++]=v;}
            }
            if(n>max){max=n;largest=seed+1;}
        }
        boolean[] result=new boolean[x.length];
        for(int i=0;i<x.length;i++)result[i]=component[i]==largest;
        return result;
    }
    static class Entry implements Comparable<Entry>{
        int id;double cost;
        Entry(int i,double c){id=i;cost=c;}
        public int compareTo(Entry e){return Double.compare(cost,e.cost);}
    }
    static class Point {
        int edge,y,x;
        double fraction,offset;
        Point(int edge,int y,int x,double fraction,double offset){
            this.edge=edge;this.y=y;this.x=x;this.fraction=fraction;this.offset=offset;
        }
    }
    static class Walk {
        Point start,end;int[] via;double length;
        Walk(Point start,Point end,int[] via,double length){
            this.start=start;this.end=end;this.via=via;this.length=length;
        }
    }
    // Project onto actual segments, retaining close alternatives for ambiguous fixes.
    List<Point> matches(int lat,int lon,boolean foot){
        ArrayList<Point> points=new ArrayList<>();
        double nearest=500;
        for(int tile=0;tile<tiles.length;tile++){
            if(tile!=0&&(Math.abs((tile-1)/COLS-row(lat))>2||Math.abs((tile-1)%COLS-col(lon))>2))continue;
            for(int i=tiles[tile];i!=-1;i=following[i]){
                if(foot?((kind[i]&4)!=0||(kind[i]&24)==24):((kind[i]&128)!=0||!regional[a[i]]))continue;
                int v=a[i],w=b[i];
                double dx=(x[w]-x[v])*.0925,dy=(y[w]-y[v])*.1112,norm=dx*dx+dy*dy;
                if(norm==0)continue;
                double t=Math.min(1,Math.max(0,((lon-x[v])*.0925*dx+(lat-y[v])*.1112*dy)/norm));
                int px=x[v]+(int)Math.round(t*(x[w]-x[v])),py=y[v]+(int)Math.round(t*(y[w]-y[v]));
                double offset=metres(lat,lon,py,px);
                if(offset>500||offset>nearest+15)continue;
                nearest=Math.min(nearest,offset);
                points.add(new Point(i,py,px,t,offset));
            }
        }
        final double limit=nearest+Math.min(15,nearest);
        points.removeIf(p->p.offset>limit);
        return points;
    }
    double gap(Point p,int node){return metres(p.y,p.x,y[node],x[node]);}
    boolean allowed(Point p,int node,boolean depart){
        if(gap(p,node)==0)return true;
        boolean forward=(node==b[p.edge])==depart;
        return (kind[p.edge]&(forward?16:8))==0;
    }
    Walk walk(int sy,int sx,int ty,int tx){
        return plan(sy,sx,ty,tx,true);
    }
    Walk plan(int sy,int sx,int ty,int tx,boolean foot){
        List<Point> starts=matches(sy,sx,foot),ends=matches(ty,tx,foot);
        if(starts.isEmpty()||ends.isEmpty())return null;
        final double penalty=6;
        double best=Double.POSITIVE_INFINITY;
        Walk result=null;
        PriorityQueue<Entry> q=new PriorityQueue<>();
        int[] prev=new int[x.length];
        double[] d=new double[x.length];Arrays.fill(d,Double.POSITIVE_INFINITY);
        Map<Integer,List<Point>> targets=new HashMap<>();
        for(Point end:ends){
            for(int i:new int[]{a[end.edge],b[end.edge]})if(!foot||allowed(end,i,false))
                targets.computeIfAbsent(i,k->new ArrayList<>()).add(end);
        }
        for(int k=0;k<starts.size();k++){
            Point start=starts.get(k);
            for(Point end:ends)if(start.edge==end.edge){
                if(foot&&end.fraction!=start.fraction&&(kind[start.edge]&(end.fraction>start.fraction?16:8))!=0)continue;
                double len=metres(start.y,start.x,end.y,end.x),score=len+penalty*(start.offset+end.offset);
                if(score<best){best=score;result=new Walk(start,end,new int[0],len);}
            }
            for(int i:new int[]{a[start.edge],b[start.edge]})if(!foot||allowed(start,i,true)){
                double cost=gap(start,i)+penalty*start.offset;
                if(cost<d[i]){prev[i]=-1-k;d[i]=cost;q.add(new Entry(i,cost));}
            }
        }
        while(!q.isEmpty()){
            Entry e=q.poll();int i=e.id;
            if(e.cost>=best)break;
            if(e.cost>d[i])continue;
            List<Point> goals=targets.get(i);
            if(goals!=null)for(Point end:goals){
                double score=d[i]+gap(end,i)+penalty*end.offset;
                if(score>=best)continue;
                int count=0,j=i;
                while(j>=0){count++;j=prev[j];}
                Point start=starts.get(-1-j);
                int[] path=new int[count];
                for(j=i;j>=0;j=prev[j])path[--count]=j;
                best=score;
                result=new Walk(start,end,path,score-penalty*(start.offset+end.offset));
            }
            for(int r=head[i];r!=-1;r=next[r]){
                if((kind[r/2]&(foot?(4|(r%2==0?16:8)):128))!=0)continue;
                int j=r%2==0?b[r/2]:a[r/2];
                double cost=d[i]+metres(y[i],x[i],y[j],x[j]);
                if(cost<d[j]){prev[j]=i;d[j]=cost;q.add(new Entry(j,cost));}
            }
        }
        return result;
    }
}
