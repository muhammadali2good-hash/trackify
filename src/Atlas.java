package app.trackify.local;
import android.view.*;
import android.graphics.*;
import java.util.*;

class Atlas extends View {
    Main m; Graph g;
    float dp,scale;int cy=33694000,cx=73064000;
    Graph.Walk route;
    int[] highlight;
    int[] start,dest;
    ArrayList<int[]> trail=new ArrayList<>(),pins=new ArrayList<>();
    Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    GestureDetector drag;
    ScaleGestureDetector zoom;
    Atlas(Main activity){
        super(activity);m=activity;dp=getResources().getDisplayMetrics().density;scale=.012f*dp;
        drag=new GestureDetector(m,new GestureDetector.SimpleOnGestureListener(){
            public boolean onDown(MotionEvent e){return true;}
            public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){
                if(!zoom.isInProgress()){cx+=Math.round(dx/scale/.832f);cy-=Math.round(dy/scale);invalidate();}return true;
            }
            public boolean onSingleTapConfirmed(MotionEvent e){
                m.pick(cy-Math.round((e.getY()-getHeight()/2)/scale),cx+Math.round((e.getX()-getWidth()/2)/scale/.832f));return true;
            }
            public boolean onDoubleTap(MotionEvent e){magnify(2,e.getX(),e.getY());return true;}
        });
        zoom=new ScaleGestureDetector(m,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            public boolean onScale(ScaleGestureDetector z){magnify(z.getScaleFactor(),z.getFocusX(),z.getFocusY());return true;}
        });
    }
    void magnify(float factor,float x,float y){
        float old=scale;scale=Math.max(.00045f*dp,Math.min(.28f*dp,old*factor));
        cx+=Math.round((x-getWidth()/2)*(1/old-1/scale)/.832f);
        cy-=Math.round((y-getHeight()/2)*(1/old-1/scale));invalidate();
    }
    public boolean onTouchEvent(MotionEvent e){zoom.onTouchEvent(e);drag.onTouchEvent(e);return true;}
    float X(int x){return getWidth()/2+(x-cx)*scale*.832f;}
    float Y(int y){return getHeight()/2-(y-cy)*scale;}
    void focus(int y,int x){cy=y;cx=x;scale=.014f*dp;invalidate();}
    void fitTrail(){
        if(trail.isEmpty())return;
        int l=Integer.MAX_VALUE,r=Integer.MIN_VALUE,t=l,b=r;
        for(int[] v:trail){
            l=Math.min(l,v[1]);r=Math.max(r,v[1]);t=Math.min(t,v[0]);b=Math.max(b,v[0]);
        }
        fitBounds(l,r,t,b);
    }
    void fit(){
        int l=Integer.MAX_VALUE,r=Integer.MIN_VALUE,t=l,b=r;
        for(int i:route.via){l=Math.min(l,g.x[i]);r=Math.max(r,g.x[i]);t=Math.min(t,g.y[i]);b=Math.max(b,g.y[i]);}
        for(int[] v:new int[][]{start,dest,{route.start.y,route.start.x},{route.end.y,route.end.x}}){
            l=Math.min(l,v[1]);r=Math.max(r,v[1]);t=Math.min(t,v[0]);b=Math.max(b,v[0]);
        }
        fitBounds(l,r,t,b);
    }
    void fitBounds(int l,int r,int t,int b){
        cy=(t+b)/2;cx=(l+r)/2;scale=Math.min(.06f*dp,.75f*Math.min(getWidth()/(.832f*(r-l+1)),getHeight()/(float)(b-t+1)));invalidate();
    }
    void dot(Canvas c,int y,int x,int color){
        p.setColor(0xffffffff);c.drawCircle(X(x),Y(y),8*dp,p);p.setColor(color);c.drawCircle(X(x),Y(y),6*dp,p);
    }
    protected void onDraw(Canvas c){
        c.drawColor(0xfff4f1dc);
        int w=getWidth(),h=getHeight();
        if(g==null)return;
        float z=scale/dp;
        int min=z<.003?2:z<.008?1:0;
        int dx=(int)(w/.832/scale/2)+1,dy=(int)(h/scale/2)+1;
        p.setStrokeCap(Paint.Cap.ROUND);
        int left=Graph.col(cx-dx-10000),right=Graph.col(cx+dx+10000);
        int top=Graph.row(cy-dy-10000),bottom=Graph.row(cy+dy+10000);
        for(int tile=0;tile<g.tiles.length;tile++){
          if(tile!=0){
              int row=(tile-1)/Graph.COLS,col=(tile-1)%Graph.COLS;
              if(row<top||row>bottom||col<left||col>right)continue;
          }
          for(int i=g.tiles[tile];i!=-1;i=g.following[i]){
            int k=g.kind[i]%4;if(k<min)continue;
            int a=g.a[i],b=g.b[i];
            if(Math.max(g.x[a],g.x[b])<cx-dx||Math.min(g.x[a],g.x[b])>cx+dx||Math.max(g.y[a],g.y[b])<cy-dy||Math.min(g.y[a],g.y[b])>cy+dy)continue;
            p.setColor(k==2?0xffdfb75a:k==1?0xffbabab1:0xffd2d0bf);p.setStrokeWidth(dp*(k+1)*Math.min(1,z*150));
            c.drawLine(X(g.x[a]),Y(g.y[a]),X(g.x[b]),Y(g.y[b]),p);
        }
        }
        p.setTextSize(11*dp);p.setFakeBoldText(true);
        ArrayList<RectF> labels=new ArrayList<>();
        for(int i=0;i<g.names.length;i++){
            if(Math.abs(g.px[i]-cx)>dx||Math.abs(g.py[i]-cy)>dy)continue;
            float x=X(g.px[i]),y=Y(g.py[i]);String name=g.names[i];
            RectF box=new RectF(x-4*dp,y-14*dp,x+p.measureText(name)+4*dp,y+5*dp);
            boolean ok=box.right<w&&box.top>52*dp&&box.bottom<h-32*dp&&
                !(box.right>w-74*dp&&Math.abs(y-h/2)<95*dp);
            RectF margin=new RectF(box);margin.inset(-8*dp,-6*dp);
            for(RectF other:labels)if(RectF.intersects(margin,other)){ok=false;break;}
            if(ok){labels.add(box);p.setColor(0xdffffdec);c.drawRoundRect(box,6*dp,6*dp,p);p.setColor(0xff56554e);c.drawText(name,x,y,p);}
            if(labels.size()>32)break;
        }
        p.setStrokeWidth(4*dp);p.setColor(0xff7657db);
        if(route!=null){
            float x=X(route.start.x),y=Y(route.start.y);
            for(int i:route.via){
                c.drawLine(x,y,X(g.x[i]),Y(g.y[i]),p);
                x=X(g.x[i]);y=Y(g.y[i]);
            }
            c.drawLine(x,y,X(route.end.x),Y(route.end.y),p);
            c.drawCircle(X(route.start.x),Y(route.start.y),4*dp,p);
            c.drawCircle(X(route.end.x),Y(route.end.y),4*dp,p);
        }
        p.setColor(0xff008272);int[] prev=null;
        for(int[] v:trail){
            if(prev!=null&&v[2]==1)c.drawLine(X(prev[1]),Y(prev[0]),X(v[1]),Y(v[0]),p);
            prev=v;
        }
        if(prev!=null)dot(c,prev[0],prev[1],0xff008272);
        for(int[] v:pins)dot(c,v[0],v[1],0xff191919);
        if(start!=null)dot(c,start[0],start[1],0xff7657db);
        if(dest!=null)dot(c,dest[0],dest[1],0xffe45e38);
        if(highlight!=null)dot(c,highlight[0],highlight[1],0xff1569d0);
    }
}
