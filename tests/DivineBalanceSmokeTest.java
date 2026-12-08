package com.example.orbitalcannon;
public final class DivineBalanceSmokeTest {
    public static void main(String[] args){
        if(!DivineBalance.inCone(1,8,8,DivineBalance.SCYTHE_DOT))throw new AssertionError("forward");
        if(DivineBalance.inCone(-1,1,8,DivineBalance.SCYTHE_DOT))throw new AssertionError("rear");
        if(DivineBalance.inCone(1,8.01,8,DivineBalance.SCYTHE_DOT))throw new AssertionError("range");
        if(DivineBalance.inCone(Double.NaN,0,8,.5))throw new AssertionError("NaN");
        if(DivineBalance.BOW_RANGE/DivineBalance.BOW_SPEED!=16||DivineBalance.SHIELD_TICKS!=60)throw new AssertionError("duration");
        System.out.println("PASS divine range, cone boundaries and flight/ward timings");
    }
}
