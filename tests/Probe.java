package app.trackify.local;
import java.io.*;
import java.util.*;

public class Probe {
    public static void main(String[] args)throws Exception{
        Graph g=new Graph(new FileInputStream("assets/region.gz"));
        int[][] centres={{33598000,73047000},{33694000,73064000},{33741621,72819073},{33798202,72695330},{33772000,72751000}};
        for(int[] c:centres){
            int missing=0,longRoutes=0,same=0,total=0;
            double worst=0,offset=0;
            for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++){
                int y=c[0]+i*6000,x=c[1]+j*6000;
                int s=g.snap(y,x),t=g.snap(y+3000,x+3000);
                int[] path=g.route(s,t);
                if(path==null){missing++;continue;}
                if(path.length<2){same++;continue;}
                offset=Math.max(offset,Math.max(Graph.metres(y,x,g.y[s],g.x[s]),Graph.metres(y+3000,x+3000,g.y[t],g.x[t])));
                total++;
                double length=0;
                for(int a=1;a<path.length;a++){
                    int p=path[a-1],q=path[a];
                    length+=Graph.metres(g.y[p],g.x[p],g.y[q],g.x[q]);
                }
                if(length>2000)longRoutes++;
                worst=Math.max(worst,length);
            }
            System.out.printf(Locale.US,"%d paths=%d missing=%d same=%d long=%d max=%.0f m offset=%.0f m%n",c[0],total,missing,same,longRoutes,worst,offset);
        }
    }
}
