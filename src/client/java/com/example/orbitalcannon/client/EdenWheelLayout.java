package com.example.orbitalcannon.client;
import java.util.ArrayList;
import java.util.List;
/** Cached horizontal spans rather than one GUI quad per pixel each frame. */
final class EdenWheelLayout {
    record Span(int x0,int x1,int y,int sector){}
    static int sector(double x,double y,double deadZone){
        if(x*x+y*y<deadZone*deadZone)return -1;
        return Math.floorMod((int)Math.round((Math.atan2(y,x)+Math.PI/2)/(Math.PI/4)),8);
    }
    private static int cell(int x,int y,int inner,int outer){
        int rr=x*x+y*y;
        if(rr>outer*outer||rr<inner*inner)return -1;
        double angle=Math.atan2(y,x)+Math.PI/2;
        if(Math.abs(Math.sin(angle*4))>.96)return -1;
        return sector(x,y,0);
    }
    static List<Span> spans(int inner,int outer){
        var result=new ArrayList<Span>();
        for(int y=-outer;y<=outer;y++){
            int start=-outer,prev=-1;
            for(int x=-outer;x<=outer+1;x++){
                int k=x>outer?-1:cell(x,y,inner,outer);
                if(k!=prev){if(prev>=0)result.add(new Span(start,x,y,prev));start=x;prev=k;}
            }
        }
        return List.copyOf(result);
    }
    private EdenWheelLayout(){}
}
