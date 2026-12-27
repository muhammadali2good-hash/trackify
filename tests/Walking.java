package app.trackify.local;
import java.io.*;
import java.util.zip.*;
class Walking {
    static Graph line(int flags)throws IOException{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(DataOutputStream out=new DataOutputStream(new GZIPOutputStream(bytes))){
            out.writeInt(4);out.writeInt(3);out.writeInt(0);
            for(int x=0;x<=30000;x+=10000){out.writeInt(0);out.writeInt(x);}
            for(int i=0;i<3;i++){out.writeInt(i);out.writeInt(i+1);out.writeByte(i==1?flags:0);}
        }
        return new Graph(new ByteArrayInputStream(bytes.toByteArray()));
    }
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        Graph g=line(8);
        Graph.Walk w=g.walk(100,11000,200,15000);
        check(Preview.legs(g,w).get(0).heading.equals("East"));
        check(Preview.legs(g,g.walk(0,1000,0,1000)).isEmpty());
        check(new Preview.Leg(0,0,1000,0,111,0).heading.equals("North"));
        check(new Preview.Leg(0,0,0,-1000,92,0).heading.equals("West"));
        check(w!=null&&w.via.length==0&&Math.abs(w.length-370)<.01);
        check(w.start.x==11000&&w.start.y==0&&w.end.x==15000&&w.end.y==0);
        check(Math.abs(w.start.offset-11.12)<.01&&Math.abs(w.end.offset-22.24)<.01);
        check(g.walk(0,15000,0,11000)==null);
        check(g.walk(0,25000,0,5000)==null);
        check(g.walk(0,5000,0,25000).length==1850);
        check(line(16).walk(0,5000,0,25000)==null);
        check(line(16).walk(0,25000,0,5000).length==1850);
        check(line(4).walk(0,5000,0,25000)==null);
        check(line(32).walk(0,25000,0,5000)!=null);
        check(g.walk(10000,0,0,0)==null);
        System.out.println("Directed graph, same-edge fractions, offsets, blocked crossings and distance cap OK");
    }
}
