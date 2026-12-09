package com.example.orbitalcannon.client;
import com.example.orbitalcannon.EdenMode;
import java.util.HashSet;
public class EdenVisualSmokeTest{
    public static void main(String[] args){
        var colors=new HashSet<Integer>();
        for(var mode:EdenMode.values())if(!colors.add(EdenVisualStyle.color(mode)))throw new AssertionError("distinct mode palette");
        for(int i=0;i<8;i++){
            double a=i*Math.PI/4-Math.PI/2;
            if(EdenWheelLayout.sector(80*Math.cos(a),80*Math.sin(a),20)!=i)throw new AssertionError("sector "+i);
        }
        if(EdenWheelLayout.sector(0,0,20)!=-1)throw new AssertionError("dead zone");
        var spans=EdenWheelLayout.spans(77,116);
        if(spans.size()>2000||spans.isEmpty())throw new AssertionError("span budget "+spans.size());
        for(var s:spans)if(s.x1()<=s.x0()||s.sector()<0||s.sector()>7)throw new AssertionError("bad span");
        for(int yaw=-180;yaw<=180;yaw+=15)for(int pitch=-90;pitch<=90;pitch+=5)for(boolean left:new boolean[]{false,true}){
            var p=EdenLensPose.relative(Math.toRadians(yaw),Math.toRadians(pitch),left,false,0);
            double dist=Math.sqrt(p.x()*p.x()+p.y()*p.y()+p.z()*p.z());
            if(Math.abs(dist-Math.sqrt(1.05*1.05+.43*.43+.22*.22))>1e-8||dist<p.radius()*1.15)throw new AssertionError("unsafe lens pose");
        }
        if(EdenVisualStyle.lensStrength(EdenMode.HORIZON,true,false)<=EdenVisualStyle.lensStrength(EdenMode.HORIZON,false,false))throw new AssertionError("charge lens");
        System.out.println("PASS Eden mode palette, cached radial sectors and full pitch lens pose ("+spans.size()+" spans)");
    }
}
