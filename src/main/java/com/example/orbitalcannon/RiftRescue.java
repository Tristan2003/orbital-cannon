package com.example.orbitalcannon;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Automatic emergency extraction only when the player's footing will be cut. */
final class RiftRescue {
    static boolean extract(ServerLevel level,ServerPlayer p,BlockPos ground,double radius){
        double dx=p.getX()-ground.getX()-.5,dz=p.getZ()-ground.getZ()-.5;
        double distance=Math.hypot(dx,dz);
        if(distance>radius+2)return true;
        double angle=distance<.001?0:Math.atan2(dz,dx);
        // Prefer the nearest outward landing, then search neighbouring angles.
        // No chunk tickets, block placement, or permanent invulnerability.
        for(int ring=0;ring<8;ring++)for(int step=0;step<24;step++){
            int signed=step==0?0:((step+1)/2)*(step%2==1?1:-1);
            double a=angle+signed*Math.PI/12.;
            double r=Math.max(radius+4,32)+ring*4;
            int x=(int)Math.floor(ground.getX()+.5+r*Math.cos(a));
            int z=(int)Math.floor(ground.getZ()+.5+r*Math.sin(a));
            if(!level.hasChunkAt(new BlockPos(x,ground.getY(),z)))continue;
            int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING,x,z);
            BlockPos feet=new BlockPos(x,y,z),floor=feet.below();
            if(y<=level.getMinY()||!level.getWorldBorder().isWithinBounds(feet))continue;
            var support=level.getBlockState(floor);
            if(!support.isFaceSturdy(level,floor,Direction.UP)||!support.getFluidState().isEmpty()
                ||support.is(Blocks.MAGMA_BLOCK)||support.is(Blocks.CACTUS)
                ||support.is(Blocks.CAMPFIRE)||support.is(Blocks.SOUL_CAMPFIRE))continue;
            if(!level.getBlockState(feet).isAir()||!level.getBlockState(feet.above()).isAir())continue;
            if(p.teleportTo(level,x+.5,y,z+.5,Set.of(),p.getYRot(),p.getXRot(),false)){
                p.setDeltaMovement(Vec3.ZERO);p.resetFallDistance();
                return true;
            }
        }
        return false;
    }
    private RiftRescue(){}
}
