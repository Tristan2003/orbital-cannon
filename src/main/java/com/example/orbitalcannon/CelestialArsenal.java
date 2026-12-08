package com.example.orbitalcannon;

import com.example.orbitalcannon.network.CelestialVisualPayload;
import com.example.orbitalcannon.network.RelicStatePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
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
        JUDGEMENT(64,24,CelestialBalance.JUDGEMENT_RADIUS), HALO(48,120,9),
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
        // Keep the existing global workload cap to bound concurrent entity scans.
        if(ACTIVE.size()>=MAX_CASTS){
            Fx.sound(level,player.position(),OrbitalSounds.RELIC_REJECT,.55f,1f);feedback(player,kind,0,0,RelicStatePayload.BUSY);return false;
        }
        // Cherubs are summoned around the caster, even while looking at sky.
        if(kind==Kind.CHERUB){
            begin(new Cast(level,player,kind,player.position(),null));
            Fx.sound(level,player.position(),OrbitalSounds.RELIC_CHERUB,.85f,1f);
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
        if(tracked==null&&!block){Fx.sound(level,player.position(),OrbitalSounds.RELIC_REJECT,.55f,1f);feedback(player,kind,0,0,RelicStatePayload.NO_TARGET);return false;}
        Vec3 center=tracked!=null?tracked.position():end.add(0,.08,0);
        if(!loaded(level,center)){Fx.sound(level,player.position(),OrbitalSounds.RELIC_REJECT,.55f,1f);feedback(player,kind,0,0,RelicStatePayload.UNLOADED);return false;}
        begin(new Cast(level,player,kind,center,tracked));
        Fx.sound(level,player.position(),switch(kind){
            case JUDGEMENT->OrbitalSounds.RELIC_SPEAR;
            case HALO->OrbitalSounds.RELIC_HALO;
            case CHOIR->OrbitalSounds.RELIC_CHOIR;
            case CHERUB->OrbitalSounds.RELIC_CHERUB;
        },.85f,1f);
        return true;
    }
    private static boolean loaded(ServerLevel level,Vec3 p){
        return level.hasChunkAt(new BlockPos((int)Math.floor(p.x),(int)Math.floor(p.y),(int)Math.floor(p.z)));
    }
    static void tick(MinecraftServer server){
        ACTIVE.removeIf(CelestialArsenal::tickWithFeedback);
    }
    static void clear(){ACTIVE.clear();}
    private static void feedback(ServerPlayer player,Kind kind,int id,int age,int event){
        if(ServerPlayNetworking.canSend(player,RelicStatePayload.TYPE))
            ServerPlayNetworking.send(player,new RelicStatePayload(kind.ordinal(),id,age,kind.duration,event));
    }
    private static void begin(Cast c){
        ACTIVE.add(c);
        feedback(c.owner,c.kind,c.visualId,0,RelicStatePayload.ACTIVE);
    }
    private static boolean tickWithFeedback(Cast c){
        boolean done=tickCast(c);
        if(done&&c.owner.isAlive()&&c.owner.level()==c.level&&c.level.players().contains(c.owner))
            feedback(c.owner,c.kind,c.visualId,c.age,c.age>=c.kind.duration?RelicStatePayload.FINISHED:RelicStatePayload.CANCELLED);
        return done;
    }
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
            if(c.age==c.kind.duration){
                judgementBlast(c);
                return true;
            }
        }else{
            if(c.age%CelestialBalance.HALO_PULSE_INTERVAL==0&&c.age<c.kind.duration)
                Fx.sound(c.level,c.center,OrbitalSounds.HALO_PULSE,.68f,1f);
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
                    // Six controlled pulses during the six-second prison; no per-tick damage spam.
                    if(c.age%CelestialBalance.HALO_PULSE_INTERVAL==0&&c.age<c.kind.duration)
                        damage(c,(LivingEntity)e,CelestialBalance.HALO_DAMAGE);
                }else if(e instanceof Projectile projectile&&projectile.getOwner() instanceof LivingEntity owner&&owner instanceof Enemy){
                    // Only hostile-owned projectiles, not the player's arrows.
                    double ux=r>.05?dx/r:1,uz=r>.05?dz/r:0;
                    e.push((ux*CelestialBalance.HALO_DEFLECTION-v.x)*.80,(.22-v.y)*.5,(uz*CelestialBalance.HALO_DEFLECTION-v.z)*.80);
                    // Bound the added deflection visuals independently of projectile count.
                    if(c.age%4==0 && c.deflectionFx++<2){
                        visualBolt(c,e.position(),e.position().add(ux*2,.35,uz*2));
                        if(c.deflectionFx==1)Fx.sound(c.level,e.position(),OrbitalSounds.HALO_DEFLECT,.52f,1f);
                    }
                }
            }
            if(c.age>=c.kind.duration){Fx.sound(c.level,c.center,OrbitalSounds.HALO_CLOSE,.68f,1f);return true;}
        }
        c.age++;
        return false;
    }
    private static void visualSnapshot(Cast c){
        if(c.age%4!=0 && c.age!=c.kind.duration-1 && c.age!=c.kind.duration)return;
        if(c.age>0)feedback(c.owner,c.kind,c.visualId,c.age,RelicStatePayload.ACTIVE);
        int kind=switch(c.kind){case JUDGEMENT->0;case HALO->1;case CHOIR->2;case CHERUB->3;};
        // Attach only moving effects; Judgement locks to the impact coordinates on tick 24.
        int anchor=c.kind==Kind.CHERUB?c.owner.getId():
            c.kind==Kind.JUDGEMENT&&c.age<c.kind.duration&&c.tracked!=null&&c.tracked.isAlive()
                &&c.tracked.level()==c.level&&c.tracked.distanceToSqr(c.owner.position())<=96.*96.
                &&loaded(c.level,c.tracked.position())?c.tracked.getId():0;
        sendVisual(c.level,c.center,new CelestialVisualPayload(c.visualId,kind,c.age,
                pack(c.center.x),pack(c.center.y),pack(c.center.z),anchor));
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
    private static void judgementBlast(Cast c){
        // A real server-side radial blast, without vanilla explosion particles,
        // block excavation, fire, or collateral damage to friendly entities.
        Fx.sound(c.level,c.center,OrbitalSounds.SPEAR_IMPACT,1.05f,1f);
        List<LivingEntity> victims=new ArrayList<>();
        double radius=CelestialBalance.JUDGEMENT_RADIUS;
        for(Entity e:c.level.getAllEntities())
            if(hostile(e)&&e.distanceToSqr(c.center)<=radius*radius)victims.add((LivingEntity)e);
        for(LivingEntity e:victims){
            double dx=e.getX()-c.center.x,dz=e.getZ()-c.center.z,n=Math.hypot(dx,dz);
            double distance=Math.sqrt(e.distanceToSqr(c.center));
            double force=CelestialBalance.blastPush(distance),lift=CelestialBalance.blastLift(distance);
            if(n>.001)e.push(dx/n*force,lift,dz/n*force);
            else e.push(0,lift,0);
            damage(c,e,CelestialBalance.blastDamage(distance));
        }
    }
    private static void damage(Cast c,LivingEntity target,int amount){
        if(amount<=0||!hostile(target))return;
        var source=c.level.getServer().createCommandSourceStack().withLevel(c.level).withPosition(c.center).withSuppressedOutput();
        c.level.getServer().getCommands().performPrefixedCommand(source,"damage "+target.getUUID()+" "+amount+" minecraft:magic");
    }
    private static boolean tickChoir(Cast c){
        if(c.age>=CelestialPattern.CHOIR_CHARGE){
            double radius=CelestialPattern.waveRadius(c.age);
            if(c.age==CelestialPattern.CHOIR_CHARGE)
                Fx.sound(c.level,c.center,OrbitalSounds.CHOIR_RELEASE,1.05f,1f);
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
                if(n>.001)e.push(dx/n*CelestialBalance.CHOIR_PUSH,CelestialBalance.CHOIR_LIFT,dz/n*CelestialBalance.CHOIR_PUSH);
                else e.push(0,CelestialBalance.CHOIR_LIFT,0);
                damage(c,e,CelestialBalance.CHOIR_DAMAGE);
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
        visualBolt(c,from,to);
        damage(c,target,amount);
    }
    private static boolean tickCherub(Cast c){
        // Six sentinels fire in succession rather than six packets of damage
        // in the same tick. Visibility is checked from the caster.
        if(c.age>0&&c.age%5==0){
            int i=(c.age/5-1)%CelestialPattern.SENTINELS;
            Vec3 node=offset(c.center,CelestialPattern.cherubNode(c.age,i));
            var target=nearestHostile(c,node,CelestialPattern.CHERUB_RANGE);
            if(target!=null){
                bolt(c,node,target,CelestialBalance.CHERUB_BOLT_DAMAGE);
                Fx.sound(c.level,node,OrbitalSounds.CHERUB_BOLT,.56f,1f);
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
                }
                damage(c,target,CelestialBalance.CHERUB_FINAL_DAMAGE);
                Fx.sound(c.level,to,OrbitalSounds.CHERUB_FINAL,.95f,1f);
            }
        }
        return ++c.age>=c.kind.duration;
    }
    private CelestialArsenal(){}
}
