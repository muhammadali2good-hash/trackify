package app.trackify.local;
import java.util.*;
import java.io.*;
import java.util.zip.*;

class Graph {
    static final int ROWS=50,COLS=74;
    int[] tiles=new int[ROWS*COLS+1],following;
    static int row(int y){return Math.min(ROWS-1,Math.max(0,(y-33420000)/10000));}
    static int col(int x){return Math.min(COLS-1,Math.max(0,(x-72560000)/10000));}
    int[] component;int largest;
    int[] y,x,a,b,head,next,py,px;
    String[] names;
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
                if(kind[i]>=4)continue;
                next[2*i]=head[s];head[s]=2*i;
                next[2*i+1]=head[t];head[t]=2*i+1;
            }
            // Identify the regional network without inventing links across disconnected roads.
            component=new int[n];
            int[] queue=new int[n];int max=0;
            for(int seed=0;seed<n;seed++)if(head[seed]>=0&&component[seed]==0){
                int size=1;queue[0]=seed;component[seed]=seed+1;
                for(int pos=0;pos<size;pos++){
                    for(int r=head[queue[pos]];r!=-1;r=next[r]){
                        int j=r%2==0?b[r/2]:a[r/2];
                        if(component[j]==0){component[j]=seed+1;queue[size++]=j;}
                    }
                }
                if(size>max){max=size;largest=seed+1;}
            }
            for(int i=0;i<k;i++){
                py[i]=in.readInt();px[i]=in.readInt();
                byte[] bytes=new byte[in.readUnsignedShort()];in.readFully(bytes);
                names[i]=new String(bytes,"UTF-8");
            }
        }
    }
    int snap(int v,int u){
        double best=500;int id=-1;
        for(int i=0;i<x.length;i++)if(component[i]==largest&&head[i]>=0&&Math.abs(y[i]-v)<4600){
            double d=metres(v,u,y[i],x[i]);
            if(d<best){best=d;id=i;}
        }
        return id;
    }
    static class Entry implements Comparable<Entry>{
        int id;double cost;
        Entry(int i,double c){id=i;cost=c;}
        public int compareTo(Entry e){return Double.compare(cost,e.cost);}
    }
    int[] route(int s,int t){
        if(s<0||t<0)return null;
        PriorityQueue<Entry> q=new PriorityQueue<>();
        int[] prev=new int[x.length];
        double[] d=new double[x.length];Arrays.fill(d,Double.POSITIVE_INFINITY);
        d[s]=0;q.add(new Entry(s,0));
        while(!q.isEmpty()){
            Entry e=q.poll();int i=e.id;
            if(e.cost>d[i])continue;
            if(i==t){
                int count=1;for(int j=t;j!=s;j=prev[j])count++;
                int[] path=new int[count];
                for(int j=t;count>0;j=prev[j])path[--count]=j;
                return path;
            }
            for(int r=head[i];r!=-1;r=next[r]){
                int j=r%2==0?b[r/2]:a[r/2];
                double cost=d[i]+metres(y[i],x[i],y[j],x[j]);
                if(cost<d[j]){prev[j]=i;d[j]=cost;q.add(new Entry(j,cost));}
            }
        }
        return null;
    }
}
