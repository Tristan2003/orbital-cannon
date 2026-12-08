package com.example.orbitalcannon;
public final class DivineBalanceSmokeTest {
    public static void main(String[] args){
        if(!DivineBalance.inCone(1,8,8,DivineBalance.SCYTHE_DOT))throw new AssertionError("forward");
        if(DivineBalance.inCone(-1,1,8,DivineBalance.SCYTHE_DOT))throw new AssertionError("rear");
        if(DivineBalance.inCone(1,8.01,8,DivineBalance.SCYTHE_DOT))throw new AssertionError("range");
        if(DivineBalance.inCone(Double.NaN,0,8,.5))throw new AssertionError("NaN");
        if(DivineBalance.BOW_RANGE/DivineBalance.BOW_SPEED!=16||DivineBalance.SHIELD_HEARTBEAT_TICKS!=10)throw new AssertionError("duration");
        if(DivineBalance.bowPower(0)!=0||DivineBalance.bowPower(20)!=1||DivineBalance.bowPower(999)!=1)throw new AssertionError("draw bounds");
        if(DivineBalance.bowPower(2)>=.1||DivineBalance.bowPower(10)<=.1||DivineBalance.bowPower(10)>=1)throw new AssertionError("partial draw");
        System.out.println("PASS divine range, cone boundaries, flight/ward timings and draw scaling");
    }
}
