package com.example.orbitalcannon;

import com.example.orbitalcannon.network.CelestialVisualPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ParticleOptions;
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
        JUDGEMENT(64,24,3), HALO(48,120,9),
        CHOIR(72,CelestialPattern.CHOIR_CHARGE+CelestialPattern.CHOIR_WAVE,18),
        CHERUB(0,CelestialPattern.CHERUB_LIFE,24);
        final int range,duration,radius;
        Kind(int range,int duration,int radius){
            this.range=range;this.duration=duration;this.radius=radius;
        }
    }
    static Item SPEAR,HALO,CHOIR,CHERUB;
    private static final List<Cast> ACTIVE=new ArrayList<>();
    private static final int MAX_CASTS=8;
    private static int nextVisualId;
    private static final class Cast {
        final ServerLevel level; final ServerPlayer owner; final Kind kind;
        final LivingEntity tracked;
        final int visualId=++nextVisualId;
        Vec3 center; int age; int deflectionFx;
        final Set<UUID> struck=new HashSet<>();
        Cast(ServerLevel level,ServerPlayer owner,Kind kind,Vec3 center,LivingEntity tracked){
            this.level=level;this.owner=owner;this.kind=kind;this.center=center;this.tracked=tracked;
        }
    }
    static void register(){
        SPEAR=piece("judgement_spear",Kind.JUDGEMENT);
        HALO=piece("seraph_halo",Kind.HALO);
        CHOIR=piece("choir_cannon",Kind.CHOIR);
        CHERUB=piece("cherub_array",Kind.CHERUB);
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
        // Cherubs are summoned around the caster, even while looking at sky.
        if(kind==Kind.CHERUB){
            ACTIVE.add(new Cast(level,player,kind,player.position(),null));
            Fx.sound(level,player.position(),OrbitalSounds.BEEP,.7f,1.7f);
            return true;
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
        if(c.kind==Kind.CHERUB){
            c.center=c.owner.position();
            if(!loaded(c.level,c.center))return true;
            visualSnapshot(c);
            return tickCherub(c);
        }
        if(c.tracked!=null&&c.tracked.isAlive()&&c.tracked.level()==c.level
                &&c.tracked.distanceToSqr(c.owner.position())<=96.*96.&&loaded(c.level,c.tracked.position()))
            c.center=c.tracked.position();
        if(!loaded(c.level,c.center))return true;
        visualSnapshot(c);
        if(c.kind==Kind.CHOIR)return tickChoir(c);
        c.deflectionFx=0;
        if(c.kind==Kind.JUDGEMENT){
            if(c.age%4==0){
                double t=c.age/(double)c.kind.duration;
                ring(c.level,c.center,3.0-2.2*t,.16,40,c.age*.18);
                tiltedRing(c.level,c.center.add(0,3.6-2.1*t,0),1.5-.85*t,.65,28,-c.age*.16);
                singularity(c.level,c.center.add(0,.8,0),.45+.35*t,c.age*.25);
            }
            if(c.age==c.kind.duration){
                orbitalBeam(c.level,c.center);
                shockwave(c.level,c.center,3.0,c.age);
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
            if(c.age%4==0){
                double a=c.age*.12;
                ring(c.level,c.center,9,.15,60,a);
                ring(c.level,c.center,8.6+.25*Math.sin(a),2.3,48,-a);
                tiltedRing(c.level,c.center.add(0,4.0,0),7.5,.22,48,a);
                tiltedRing(c.level,c.center.add(0,4.0,0),3.5,.70,32,-a*1.3);
                singularity(c.level,c.center.add(0,3.8,0),.9,a);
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
                    // Bound the added deflection visuals independently of projectile count.
                    if(c.age%4==0 && c.deflectionFx++<2)
                        curvedRay(c.level,e.position(),e.position().add(ux*2,.35,uz*2),6,c.age*.1);
                }
            }
            if(c.age>=c.kind.duration)return true;
        }
        c.age++;
        return false;
    }
    private static void visualSnapshot(Cast c){
        if(c.age%4!=0 && c.age!=c.kind.duration-1 && c.age!=c.kind.duration)return;
        int kind=switch(c.kind){case JUDGEMENT->0;case HALO->1;case CHOIR->2;case CHERUB->3;};
        sendVisual(c.level,c.center,new CelestialVisualPayload(c.visualId,kind,c.age,
                pack(c.center.x),pack(c.center.y),pack(c.center.z)));
    }
    private static int pack(double value){return (int)Math.round(value*32);}
    private static void sendVisual(ServerLevel level,Vec3 center,CelestialVisualPayload packet){
        for(ServerPlayer p:level.players())if(p.distanceToSqr(center)<=128.*128.
                &&ServerPlayNetworking.canSend(p,CelestialVisualPayload.TYPE))
            ServerPlayNetworking.send(p,packet);
    }
    private static void visualBolt(Cast c,Vec3 from,Vec3 to){
        // A separate payload keeps the target coordinates precise without changing cast state.
        for(ServerPlayer p:c.level.players())if(p.distanceToSqr(from)<=128.*128.
                &&ServerPlayNetworking.canSend(p,com.example.orbitalcannon.network.CelestialBoltPayload.TYPE))
            ServerPlayNetworking.send(p,new com.example.orbitalcannon.network.CelestialBoltPayload(
                pack(from.x),pack(from.y),pack(from.z),pack(to.x),pack(to.y),pack(to.z)));
    }
    private static Vec3 offset(Vec3 center,CelestialPattern.Point p){
        return center.add(p.x(),p.y(),p.z());
    }
    private static void mote(ServerLevel level,Vec3 p){
        singularity(level,p,.34,p.x*.3+p.z*.2);
    }
    private static void damage(Cast c,LivingEntity target,int amount){
        if(!hostile(target))return;
        var source=c.level.getServer().createCommandSourceStack().withLevel(c.level).withPosition(c.center).withSuppressedOutput();
        c.level.getServer().getCommands().performPrefixedCommand(source,"damage "+target.getUUID()+" "+amount+" minecraft:magic");
    }
    private static boolean tickChoir(Cast c){
        if(c.age<CelestialPattern.CHOIR_CHARGE){
            if(c.age%3==0){
                for(int i=0;i<CelestialPattern.SENTINELS;i++){
                    Vec3 node=offset(c.center,CelestialPattern.choirNode(c.age,i));
                    mote(c.level,node);
                    curvedRay(c.level,node,c.center.add(0,1.0,0),7,c.age*.12+i);
                }
                ring(c.level,c.center,5.5*(1-.7*c.age/(double)CelestialPattern.CHOIR_CHARGE),.14,40,c.age*.13);
                singularity(c.level,c.center.add(0,1.0,0),.5,c.age*.18);
            }
            if(c.age%6==0)Fx.sound(c.level,c.center,OrbitalSounds.HEART_PULSE,.72f,.85f+c.age*.025f);
        }else{
            double radius=CelestialPattern.waveRadius(c.age);
            if(c.age==CelestialPattern.CHOIR_CHARGE)
                Fx.sound(c.level,c.center,OrbitalSounds.DISCHARGE_CRACK,1.1f,1.55f);
            if(c.age%2==0||c.age==c.kind.duration-1){
                shockwave(c.level,c.center,radius,c.age);
            }
            // The advancing shockwave affects each hostile once per cast.
            List<LivingEntity> victims=new ArrayList<>();
            for(Entity e:c.level.getAllEntities()){
                if(!hostile(e)||c.struck.contains(e.getUUID()))continue;
                double dx=e.getX()-c.center.x,dz=e.getZ()-c.center.z;
                if(Math.hypot(dx,dz)<=radius&&Math.abs(e.getY()-c.center.y)<=4.)
                    victims.add((LivingEntity)e);
            }
            for(LivingEntity e:victims){
                c.struck.add(e.getUUID());
                double dx=e.getX()-c.center.x,dz=e.getZ()-c.center.z,n=Math.hypot(dx,dz);
                if(n>.001)e.push(dx/n*1.15,.42,dz/n*1.15);
                else e.push(0,.42,0);
                damage(c,e,18);
            }
        }
        return ++c.age>=c.kind.duration;
    }
    private static LivingEntity nearestHostile(Cast c,Vec3 origin,double range){
        LivingEntity best=null;double bestDist=range*range;
        for(Entity e:c.level.getAllEntities()){
            if(!hostile(e))continue;
            double d=e.distanceToSqr(origin);
            if(d<=bestDist&&c.owner.distanceToSqr(e.position())<=range*range&&c.owner.hasLineOfSight(e)){
                bestDist=d;best=(LivingEntity)e;
            }
        }
        return best;
    }
    private static void bolt(Cast c,Vec3 from,LivingEntity target,int amount){
        Vec3 to=target.position().add(0,.8,0);
        int samples=Math.max(2,Math.min(18,(int)Math.ceil(from.distanceTo(to))));
        visualBolt(c,from,to);
        curvedRay(c.level,from,to,samples,c.age*.15);
        singularity(c.level,to,.28,c.age*.13);
        damage(c,target,amount);
    }
    private static boolean tickCherub(Cast c){
        if(c.age%3==0){
            for(int i=0;i<CelestialPattern.SENTINELS;i++){
                Vec3 node=offset(c.center,CelestialPattern.cherubNode(c.age,i));
                mote(c.level,node);
            }
        }
        // Six sentinels fire in succession rather than six packets of damage
        // in the same tick. Visibility is checked from the caster.
        if(c.age>0&&c.age%5==0){
            int i=(c.age/5-1)%CelestialPattern.SENTINELS;
            Vec3 node=offset(c.center,CelestialPattern.cherubNode(c.age,i));
            var target=nearestHostile(c,node,CelestialPattern.CHERUB_RANGE);
            if(target!=null){
                bolt(c,node,target,6);
                Fx.sound(c.level,node,OrbitalSounds.BEEP,.35f,1.8f);
            }
        }
        if(c.age==c.kind.duration-1){
            var target=nearestHostile(c,c.center,CelestialPattern.CHERUB_RANGE);
            if(target!=null){
                // Converge the six beams visually, but apply finisher damage once.
                Vec3 to=target.position().add(0,.8,0);
                for(int i=0;i<CelestialPattern.SENTINELS;i++){
                    Vec3 from=offset(c.center,CelestialPattern.cherubNode(c.age,i));
                    visualBolt(c,from,to);
                    curvedRay(c.level,from,to,14,c.age*.12+i);
                }
                shockwave(c.level,to,1.5,c.age);
                singularity(c.level,to,.65,c.age*.12);
                damage(c,target,18);
                Fx.sound(c.level,to,OrbitalSounds.SHAFT_CONTACT,.8f,1.6f);
            }
        }
        return ++c.age>=c.kind.duration;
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
    // Shared singularity palette: white radiance, cyan plasma, violet orbital
    // traces and dark ink. These are server-synchronized vanilla particles,
    // not depth-aware shader refraction or opaque event horizons.
    private static void light(ServerLevel level,double x,double y,double z,boolean plasma){
        emit(level,plasma?ParticleTypes.SOUL_FIRE_FLAME:ParticleTypes.END_ROD,x,y,z);
    }
    private static void emit(ServerLevel level,ParticleOptions particle,double x,double y,double z){
        Vec3 at=new Vec3(x,y,z);
        for(ServerPlayer p:level.players())if(p.distanceToSqr(at)<=128.*128.)
            level.sendParticles(p,particle,true,true,x,y,z,1,0,0,0,0);
    }
    private static void tiltedRing(ServerLevel level,Vec3 p,double radius,double tilt,int count,double phase){
        double ct=Math.cos(tilt),st=Math.sin(tilt),cp=Math.cos(phase),sp=Math.sin(phase);
        for(int i=0;i<count;i++){
            double a=i*Math.PI*2/count;
            double x=radius*Math.cos(a),z=radius*Math.sin(a)*ct;
            light(level,p.x+x*cp-z*sp,p.y+radius*Math.sin(a)*st,p.z+x*sp+z*cp,i%3!=0);
        }
    }
    private static void singularity(ServerLevel level,Vec3 p,double radius,double phase){
        emit(level,ParticleTypes.SQUID_INK,p.x,p.y,p.z);
        tiltedRing(level,p,radius,.35,12,phase);
        for(int i=0;i<4;i++){
            double a=phase+i*Math.PI/2;
            emit(level,ParticleTypes.REVERSE_PORTAL,p.x+Math.cos(a)*radius*1.4,p.y+.15*Math.sin(a*2),p.z+Math.sin(a)*radius*1.4);
        }
    }
    private static void orbitalBeam(ServerLevel level,Vec3 p){
        // Preserve the original 50-block visual reach; dense axial samples and
        // two intertwined plasma filaments make a single luminous column.
        for(int i=0;i<=120;i++){
            double y=i*50.0/120.0;
            light(level,p.x,p.y+y,p.z,false);
            if(i%3==0){
                double a=i*.24;
                double r=.44+.22*Math.sin(Math.PI*i/120.);
                light(level,p.x+r*Math.cos(a),p.y+y,p.z+r*Math.sin(a),true);
                light(level,p.x-r*Math.cos(a),p.y+y,p.z-r*Math.sin(a),true);
            }
            if(i%10==0)emit(level,ParticleTypes.REVERSE_PORTAL,p.x,p.y+y,p.z);
        }
        singularity(level,p.add(0,.65,0),.8,0);
        tiltedRing(level,p.add(0,.4,0),1.7,.3,32,.7);
    }
    private static void shockwave(ServerLevel level,Vec3 p,double radius,int age){
        ring(level,p,radius,.24,64,age*.09);
        ring(level,p,Math.max(.1,radius-.4),.60,40,-age*.11);
        tiltedRing(level,p.add(0,.55,0),Math.max(.1,radius*.86),.12,28,age*.07);
    }
    private static void curvedRay(ServerLevel level,Vec3 from,Vec3 to,int samples,double phase){
        double dx=to.x-from.x,dz=to.z-from.z,n=Math.hypot(dx,dz);
        double sx=n>1e-6?-dz/n:1,sz=n>1e-6?dx/n:0;
        for(int j=0;j<=samples;j++){
            double t=j/(double)samples;
            Vec3 q=from.lerp(to,t);
            double bow=Math.sin(Math.PI*t)*.65*Math.sin(phase);
            light(level,q.x+sx*bow,q.y+.25*Math.sin(Math.PI*t),q.z+sz*bow,j%3!=0);
        }
    }
    private CelestialArsenal(){}
}
