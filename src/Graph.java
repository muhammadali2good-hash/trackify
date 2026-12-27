package app.trackify.local;
import java.util.*;
import java.io.*;
import java.util.zip.*;

class Graph {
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
            a=new int[m];b=new int[m];kind=new byte[m];next=new int[2*m];
            names=new String[k];py=new int[k];px=new int[k];
            for(int i=0;i<n;i++){y[i]=in.readInt();x[i]=in.readInt();}
            for(int i=0;i<m;i++){
                int s=a[i]=in.readInt(),t=b[i]=in.readInt();
                kind[i]=in.readByte();
                if(kind[i]>=4)continue;
                next[2*i]=head[s];head[s]=2*i;
                next[2*i+1]=head[t];head[t]=2*i+1;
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
        for(int i=0;i<x.length;i++)if(head[i]>=0&&Math.abs(y[i]-v)<4600){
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
