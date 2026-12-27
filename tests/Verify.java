package app.trackify.local;
import java.io.*;
public class Verify {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        check(Stats.sample(-1,200,10)&&!Stats.sample(200,6000,10)&&Stats.sample(200,10200,10)&&!Stats.sample(200,10200,80));
        check(!Stats.link(1,10001,"a","b")&&!Stats.link(1,60001,"a","a")&&Stats.link(1,10001,"a","a"));
        check(Stats.plausible(110,10000)&&!Stats.plausible(10000,10000));
        check(Stats.delta(-1,500)==0&&Stats.delta(500,501)==1&&Stats.delta(501,2)==0);
        check(Math.abs(Graph.metres(33600000,73000000,33601000,73000000)-111.2)<.01);
        System.out.println("GPS interval, accuracy, day, gap, steps and distance OK");
        Graph g=new Graph(new FileInputStream("assets/region.gz"));
        System.out.println(g.x.length+" nodes "+g.a.length+" edges "+g.names.length+" labels");
        check(g.snap(0,0)==-1&&g.route(-1,0)==null);
        int[][] areas={{33598000,73047000},{33694000,73064000},{33741621,72819073},{33798202,72695330},{33772000,72751000}};
        for(int[] p:areas){
            int n=0,k=0;
            for(int i=0;i<g.x.length;i++)if(Graph.metres(p[0],p[1],g.y[i],g.x[i])<2500)n++;
            for(int i=0;i<g.px.length;i++)if(Graph.metres(p[0],p[1],g.py[i],g.px[i])<2500)k++;
            int a=g.snap(p[0],p[1]),b=g.snap(p[0]+3000,p[1]+3000);
            int[] route=g.route(a,b);
            check(n>1000&&k>10&&route!=null&&route.length>1&&route[0]==a&&route[route.length-1]==b);
            double length=0;
            for(int i=1;i<route.length;i++){
                int v=route[i-1],u=route[i];
                boolean connected=false;
                for(int r=g.head[v];r!=-1;r=g.next[r])if((r%2==0?g.b[r/2]:g.a[r/2])==u)connected=true;
                check(connected);
                length+=Graph.metres(g.y[v],g.x[v],g.y[u],g.x[u]);
            }
            System.out.print("metres="+Math.round(length)+" "+p[0]+" nodes="+n+" labels="+k+" local="+(route==null?0:route.length)+" links:");
            for(int[] other:areas){check(g.route(a,g.snap(other[0],other[1]))!=null);System.out.print(" +");}
            System.out.println();
        }
    }
}
