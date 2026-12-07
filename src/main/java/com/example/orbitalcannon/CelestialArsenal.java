package com.example.orbitalcannon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Smaller, non-terrain-destructive celestial abilities. All gameplay runs on server. */
final class CelestialArsenal {
    enum Kind {
        JUDGEMENT(64,24,3), HALO(48,120,9);
        final int range,duration,radius;
        Kind(int range,int duration,int radius){
            this.range=range;this.duration=duration;this.radius=radius;
        }
    }
    static Item SPEAR,HALO;
    private static final List<Cast> ACTIVE=new ArrayList<>();
    private static final int MAX_CASTS=8;
    private static final class Cast {
        final ServerLevel level; final ServerPlayer owner; final Kind kind;
        final LivingEntity tracked;
        Vec3 center; int age;
        Cast(ServerLevel level,ServerPlayer owner,Kind kind,Vec3 center,LivingEntity tracked){
            this.level=level;this.owner=owner;this.kind=kind;this.center=center;this.tracked=tracked;
        }
    }
    static void register(){
        SPEAR=piece("judgement_spear",Kind.JUDGEMENT);
        HALO=piece("seraph_halo",Kind.HALO);
    }
    private static Item piece(String name,Kind kind){
        var id=Identifier.fromNamespaceAndPath("orbitalcannon",name);
        var key=ResourceKey.create(Registries.ITEM,id);
        return Registry.register(BuiltInRegistries.ITEM,key,new CelestialRelicItem(
            new Item.Properties().setId(key).stacksTo(1).rarity(Rarity.EPIC),kind));
    }
    private static boolean hostile(Entity e){
        return e instanceof LivingEntity living&&e instanceof Enemy&&living.isAlive()&&!RiftArmor.fullSet(living);
    }
    static boolean cast(ServerLevel level,ServerPlayer player,Kind kind){
        // No per-item or per-caster cooldown; overlapping casts are allowed.
        // Keep the existing global workload cap to bound particle/entity scans.
        if(ACTIVE.size()>=MAX_CASTS){
            Fx.sound(level,player.position(),OrbitalSounds.BEEP,.35f,.55f);return false;
        }
        var hit=player.pick(kind.range,1f,false);
        Vec3 eye=player.getEyePosition(),end=hit.getLocation();
        boolean block=hit instanceof BlockHitResult&&hit.getType()==HitResult.Type.BLOCK;
        LivingEntity tracked=null;
        double best=eye.distanceToSqr(end);
        if(kind==Kind.JUDGEMENT){
            // Direct entity targeting, clipped to the first blocking terrain hit.
            for(Entity e:level.getAllEntities()){
                if(!hostile(e)||e.distanceToSqr(eye)>(kind.range+2.)*(kind.range+2.))continue;
                var intersection=e.getBoundingBox().inflate(.20).clip(eye,end);
                if(intersection.isPresent()){
                    double distance=eye.distanceToSqr(intersection.get());
                    if(distance<best){best=distance;tracked=(LivingEntity)e;}
                }
            }
        }
        if(tracked==null&&!block){Fx.sound(level,player.position(),OrbitalSounds.BEEP,.35f,.55f);return false;}
        Vec3 center=tracked!=null?tracked.position():end.add(0,.08,0);
        if(!loaded(level,center))return false;
        ACTIVE.add(new Cast(level,player,kind,center,tracked));
        Fx.sound(level,center,OrbitalSounds.BEEP,.8f,kind==Kind.JUDGEMENT?1.35f:1.05f);
        return true;
    }
    private static boolean loaded(ServerLevel level,Vec3 p){
        return level.hasChunkAt(new BlockPos((int)Math.floor(p.x),(int)Math.floor(p.y),(int)Math.floor(p.z)));
    }
    static void tick(MinecraftServer server){
        ACTIVE.removeIf(CelestialArsenal::tickCast);
        // Restrained angelic aura, only around complete sets.
        for(ServerPlayer p:server.getPlayerList().getPlayers()){
            if(!p.isAlive()||p.isSpectator()||!RiftArmor.fullSet(p)||p.tickCount%12!=0)continue;
            double angle=p.tickCount*.13;
            for(int i=0;i<3;i++){
                double a=angle+i*Math.PI*2/3;
                light((ServerLevel)p.level(),p.getX()+Math.cos(a)*.8,p.getY()+1.15+.25*Math.sin(a*2),p.getZ()+Math.sin(a)*.8,i==0);
            }
        }
    }
    static void clear(){ACTIVE.clear();}
    private static boolean tickCast(Cast c){
        if(!c.owner.isAlive()||c.owner.level()!=c.level||!c.level.players().contains(c.owner))return true;
        if(c.tracked!=null&&c.tracked.isAlive()&&c.tracked.level()==c.level
                &&c.tracked.distanceToSqr(c.owner.position())<=96.*96.&&loaded(c.level,c.tracked.position()))
            c.center=c.tracked.position();
        if(!loaded(c.level,c.center))return true;
        if(c.kind==Kind.JUDGEMENT){
            if(c.age%4==0){
                ring(c.level,c.center,3,0.16,24,c.age*.08);
                ring(c.level,c.center,1.1,2.8+(24-c.age)*.16,12,-c.age*.1);
            }
            if(c.age==c.kind.duration){
                for(int i=0;i<40;i++){
                    double y=i*1.3;
                    light(c.level,c.center.x,c.center.y+y,c.center.z,false);
                    double a=i*.62;
                    light(c.level,c.center.x+.65*Math.cos(a),c.center.y+y,c.center.z+.65*Math.sin(a),true);
                }
                ring(c.level,c.center,3,.25,32,0);
                Fx.sound(c.level,c.center,OrbitalSounds.SHAFT_CONTACT,1.2f,1.45f);
                List<LivingEntity> victims=new ArrayList<>();
                for(Entity e:c.level.getAllEntities())
                    if(hostile(e)&&e.distanceToSqr(c.center)<=9.)victims.add((LivingEntity)e);
                var source=c.level.getServer().createCommandSourceStack().withLevel(c.level).withPosition(c.center).withSuppressedOutput();
                for(LivingEntity e:victims)if(e.isAlive())
                    c.level.getServer().getCommands().performPrefixedCommand(source,"damage "+e.getUUID()+" 24 minecraft:magic");
                return true;
            }
        }else{
            if(c.age%5==0){
                double a=c.age*.07;
                ring(c.level,c.center,9,.15,32,a);
                ring(c.level,c.center,8.6,2.3,24,-a);
                ring(c.level,c.center,8.2,4.6,24,a);
            }
            if(c.age%30==0)Fx.sound(c.level,c.center,OrbitalSounds.HEART_PULSE,.55f,1.6f);
            for(Entity e:c.level.getAllEntities()){
                if(!e.isAlive()||e.isPassenger()||e==c.owner)continue;
                double dx=e.getX()-c.center.x,dy=e.getY()-c.center.y,dz=e.getZ()-c.center.z;
                double r=Math.hypot(dx,dz);
                if(r>9||dy< -3||dy>9)continue;
                var v=e.getDeltaMovement();
                if(hostile(e)){
                    // Seek a hovering layer; ordinary collisions and gravity still apply.
                    double vertical=Math.max(-.45,Math.min(.65,(3.8-dy)*.20+.12));
                    e.push(-v.x*.55-dx*.035,(vertical-v.y)*.65,-v.z*.55-dz*.035);
                    ((LivingEntity)e).resetFallDistance();
                }else if(e instanceof Projectile projectile&&projectile.getOwner() instanceof LivingEntity owner&&owner instanceof Enemy){
                    // Only hostile-owned projectiles, not the player's arrows.
                    double ux=r>.05?dx/r:1,uz=r>.05?dz/r:0;
                    e.push((ux*.9-v.x)*.65,(.12-v.y)*.4,(uz*.9-v.z)*.65);
                }
            }
            if(c.age>=c.kind.duration)return true;
        }
        c.age++;
        return false;
    }
    static void shield(ServerLevel level,LivingEntity e){
        Vec3 at=e.position();
        ring(level,at,1.15,.3,12,e.tickCount*.08);
        ring(level,at,.95,1.65,12,-e.tickCount*.08);
    }
    private static void ring(ServerLevel level,Vec3 p,double radius,double y,int count,double phase){
        for(int i=0;i<count;i++){
            double a=phase+i*Math.PI*2/count;
            light(level,p.x+radius*Math.cos(a),p.y+y,p.z+radius*Math.sin(a),i%3==0);
        }
    }
    private static void light(ServerLevel level,double x,double y,double z,boolean gold){
        // Local observers only, with a fixed sample budget and no block edits.
        for(ServerPlayer p:level.players())if(p.distanceToSqr(new Vec3(x,y,z))<=128.*128.)
            level.sendParticles(p,gold?ParticleTypes.WAX_ON:ParticleTypes.END_ROD,true,true,x,y,z,1,0,0,0,0);
    }
    private CelestialArsenal(){}
}
