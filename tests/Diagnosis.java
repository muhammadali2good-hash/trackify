package app.trackify.local;
import java.io.*;
import java.util.*;
class Diagnosis {
    static Graph g;
    // Ignore offset penalties to test whether another eligible pair enables a short measurement.
    static boolean within2km(List<Graph.Point> from,List<Graph.Point> to){
        PriorityQueue<Graph.Entry> q=new PriorityQueue<>();
        Map<Integer,Double> d=new HashMap<>();
        for(Graph.Point p:from){
            for(Graph.Point t:to)if(t.edge==p.edge&&Graph.metres(p.y,p.x,t.y,t.x)<=2000)return true;
            for(int i:new int[]{g.a[p.edge],g.b[p.edge]})q.add(new Graph.Entry(i,g.gap(p,i)));
        }
        while(!q.isEmpty()){
            Graph.Entry e=q.poll();int i=e.id;
            if(e.cost>2000)break;
            if(d.putIfAbsent(i,e.cost)!=null)continue;
            for(Graph.Point p:to)if((g.a[p.edge]==i||g.b[p.edge]==i)&&e.cost+g.gap(p,i)<=2000)return true;
            for(int r=g.head[i];r!=-1;r=g.next[r]){
                if((g.kind[r/2]&128)!=0)continue;
                int j=r%2==0?g.b[r/2]:g.a[r/2];
                if(!d.containsKey(j))q.add(new Graph.Entry(j,e.cost+Graph.metres(g.y[i],g.x[i],g.y[j],g.x[j])));
            }
        }
        return false;
    }
    static boolean separated(List<Graph.Point> from,List<Graph.Point> to){
        boolean[] seen=new boolean[g.x.length];int[] queue=new int[seen.length];int n=0;
        for(Graph.Point p:from){int i=g.a[p.edge];if(!seen[i]){queue[n++]=i;seen[i]=true;}}
        for(int k=0;k<n;k++){
            int i=queue[k];
            for(int r=g.head[i];r!=-1;r=g.next[r]){
                if((g.kind[r/2]&4)!=0)continue;
                int j=r%2==0?g.b[r/2]:g.a[r/2];
                if(!seen[j]){seen[j]=true;queue[n++]=j;}
            }
        }
        for(Graph.Point p:to)if(seen[g.a[p.edge]])return false;
        return true;
    }
    public static void main(String[] args)throws Exception{
        g=new Graph(new FileInputStream("assets/region.gz"));
        try(BufferedReader in=new BufferedReader(new FileReader("tests/offsets.csv"))){
            in.readLine();String line;
            while((line=in.readLine())!=null){
                String[] fields=line.split(",");
                int y=Integer.parseInt(fields[0]),x=Integer.parseInt(fields[1]);
                for(boolean foot:new boolean[]{false,true}){
                    Graph.Walk w=g.plan(y,x,y+3000,x+3000,foot);
                    if(foot?w!=null:w==null||w.length<=2000)continue;
                    List<Graph.Point> s=g.matches(y,x,foot),t=g.matches(y+3000,x+3000,foot);
                    System.out.println(y+","+x+","+(foot?
                        s.isEmpty()||t.isEmpty()?"no match":separated(s,t)?"separate walking components":"direction":
                        within2km(s,t)?"short alternative":"no measurement within 2 km"));
                }
            }
        }
    }
}
