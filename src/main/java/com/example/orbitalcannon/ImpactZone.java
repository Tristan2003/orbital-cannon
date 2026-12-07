package com.example.orbitalcannon;

/** Horizontal kill cylinder and separate spherical player effect radius. */
final class ImpactZone {
    static final int KILL_RADIUS=30, EFFECT_RADIUS=200;
    static boolean lethal(double dx,double dz){
        return dx*dx+dz*dz<=KILL_RADIUS*KILL_RADIUS;
    }
    private ImpactZone(){}
}
