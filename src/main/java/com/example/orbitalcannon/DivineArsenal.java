package com.example.orbitalcannon;

import com.example.orbitalcannon.network.DivineVisualPayload;
import com.example.orbitalcannon.network.AegisStatePayload;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import java.util.*;

/** Server-authoritative abilities; no item cooldowns or terrain edits. */
final class DivineArsenal {
    enum Kind { BLADE,BOW,SCYTHE,SHIELD }
    static Item BLADE,BOW,SCYTHE,SHIELD;
    private static final List<Flight> FLIGHTS=new ArrayList<>();
    private static int nextVisualId;
    private static int visualId(){nextVisualId=(nextVisualId+1)&0x0fffffff;return nextVisualId;}
    private static final Map<UUID,Ward> WARDS=new HashMap<>();
    private static final class Flight {
        final ServerLevel level; final ServerPlayer owner; final Vec3 direction;
        final int id=visualId();
        Vec3 position; double remaining; final double speed; final int damage;
        Flight(ServerLevel level,ServerPlayer owner,Vec3 direction,double power){
            this.level=level;this.owner=owner;this.direction=direction;position=owner.getEyePosition();
            remaining=DivineBalance.BOW_RANGE*power;speed=DivineBalance.BOW_SPEED*power;
            damage=Math.max(1,(int)Math.round(DivineBalance.BOW_DAMAGE*power));
        }
    }
    private static final class Ward {
        final ServerLevel level; final ServerPlayer owner; int heartbeat;
        Ward(ServerLevel level,ServerPlayer owner){this.level=level;this.owner=owner;}
    }
    static void register(){
        // Only the damage hook remains; Eden Apple owns all item registration.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity,source,amount)->{
            if(!(entity instanceof ServerPlayer player))return true;
            Ward ward=WARDS.get(player.getUUID());
            if(ward==null||!valid(ward)||amount<=0)return true;
            Entity attacker=source.getDirectEntity();
            if(attacker==null)attacker=source.getEntity();
            // Environmental damage, self damage and rear attacks are never absorbed.
            if(attacker==null||attacker==player)return true;
            Vec3 delta=attacker.position().subtract(player.position());
            if(delta.lengthSqr()<.0001||player.getLookAngle().dot(delta.normalize())<DivineBalance.SHIELD_DOT)return true;
            shieldState(ward,AegisStatePayload.HIT);
            Fx.sound(ward.level,player.position(),OrbitalSounds.AEGIS_BLOCK,.65f,1f);
            return false;
        });
    }
    private static Item piece(String name,Kind kind){
        var key=ResourceKey.create(Registries.ITEM,Identifier.fromNamespaceAndPath("orbitalcannon",name));
        var properties=new Item.Properties().setId(key).stacksTo(1).rarity(Rarity.EPIC);
        Item item=kind==Kind.BOW?new GravityBow(properties):new Item(properties);
        return Registry.register(BuiltInRegistries.ITEM,key,item);
    }
    private static final class GravityBow extends Item {
        GravityBow(Properties properties){super(properties);}
        @Override public int getUseDuration(ItemStack stack,LivingEntity user){return 72000;}
        @Override public ItemUseAnimation getUseAnimation(ItemStack stack){return ItemUseAnimation.BOW;}
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
            if(player.isSpectator())return InteractionResult.PASS;
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        @Override public boolean releaseUsing(ItemStack stack,Level level,LivingEntity entity,int remainingTime){
            double power=DivineBalance.bowPower(getUseDuration(stack,entity)-remainingTime);
            if(power<.1)return false;
            if(level instanceof ServerLevel server&&entity instanceof ServerPlayer p&&p.isAlive()&&!p.isSpectator())
                return fireBow(server,p,p.getLookAngle().normalize(),power);
            return entity instanceof Player;
        }
    }
    static boolean attack(ServerLevel level,ServerPlayer player,Item item){
        if(item==BLADE)return cast(level,player,Kind.BLADE);
        if(item==SCYTHE)return cast(level,player,Kind.SCYTHE);
        return false;
    }
    static boolean fireBow(ServerLevel level,ServerPlayer p,Vec3 dir,double power){
        if(FLIGHTS.size()>=DivineBalance.MAX_BOLTS){Fx.sound(level,p.position(),OrbitalSounds.RELIC_REJECT,.55f,1f);return false;}
        FLIGHTS.add(new Flight(level,p,dir,power));Fx.sound(level,p.position(),OrbitalSounds.BOW_FIRE,.65f+(float)power*.2f,1f);
        return true;
    }
    private static boolean eligible(Entity e){return e instanceof Mob mob&&mob.isAlive()&&!RiftArmor.fullSet(mob);}
    private static void damage(ServerLevel level,Mob target,int amount){
        if(!eligible(target))return;
        var source=level.getServer().createCommandSourceStack().withLevel(level).withPosition(target.position()).withSuppressedOutput();
        level.getServer().getCommands().performPrefixedCommand(source,"damage "+target.getUUID()+" "+amount+" minecraft:magic");
    }
    static boolean cast(ServerLevel level,ServerPlayer p,Kind kind){
        Vec3 eye=p.getEyePosition(),dir=p.getLookAngle().normalize();
        switch(kind){
            case BLADE -> {
                Vec3 end=p.pick(DivineBalance.BLADE_RANGE,1f,false).getLocation();
                Mob target=firstMob(level,eye,end,.25);
                visual(level,visualId(),DivineVisualPayload.BLADE,eye,eye.add(dir));
                Fx.sound(level,p.position(),OrbitalSounds.BLADE_SLASH,.84f,1f);
                if(target!=null){target.push(dir.x*.8,.25,dir.z*.8);damage(level,target,DivineBalance.BLADE_DAMAGE);}
            }
            case BOW -> {return false;}
            case SCYTHE -> {
                Vec3 origin=p.position(),horizontal=new Vec3(dir.x,0,dir.z);
                if(horizontal.lengthSqr()<.0001)horizontal=new Vec3(0,0,1);
                horizontal=horizontal.normalize();
                AABB bounds=new AABB(origin,origin).inflate(DivineBalance.SCYTHE_RANGE);
                for(Mob mob:level.getEntitiesOfClass(Mob.class,bounds,DivineArsenal::eligible)){
                    Vec3 offset=mob.position().subtract(origin),flat=new Vec3(offset.x,0,offset.z);
                    double distance=offset.length();
                    if(!DivineBalance.inCone(flat.lengthSqr()<.0001?1:horizontal.dot(flat.normalize()),distance,DivineBalance.SCYTHE_RANGE,DivineBalance.SCYTHE_DOT)||!p.hasLineOfSight(mob))continue;
                    Vec3 push=flat.normalize();mob.push(push.x*1.5,.42,push.z*1.5);
                    damage(level,mob,DivineBalance.SCYTHE_DAMAGE);
                }
                // Visual direction is independent of the original horizontal damage cone.
                // Longer direction segment improves pitch precision in the 1/32-block payload.
                // Preserve yaw even at the vertical poles where the look vector has no X/Z.
                double yaw=Math.toRadians(p.getYRot());
                Vec3 aim=dir;
                if(Math.hypot(dir.x,dir.z)<.012)
                    aim=new Vec3(-Math.sin(yaw)*.012,dir.y,Math.cos(yaw)*.012).normalize();
                Vec3 visualOrigin=eye.add(0,-.5,0);
                visual(level,visualId(),DivineVisualPayload.SCYTHE,visualOrigin,visualOrigin.add(aim.scale(16)),p.getId());
                Fx.sound(level,p.position(),OrbitalSounds.SCYTHE_SWEEP,.95f,1f);
            }
            case SHIELD -> {return false;}
        }
        return true;
    }
    private static Mob firstMob(ServerLevel level,Vec3 from,Vec3 to,double inflate){
        Mob nearest=null;double best=from.distanceToSqr(to);
        for(Mob mob:level.getEntitiesOfClass(Mob.class,new AABB(from,to).inflate(inflate+1),DivineArsenal::eligible)){
            var hit=mob.getBoundingBox().inflate(inflate).clip(from,to);
            if(hit.isPresent()){double d=from.distanceToSqr(hit.get());if(d<best){best=d;nearest=mob;}}
        }
        return nearest;
    }
    private static boolean holdingShield(ServerPlayer p){return isWard(p.getMainHandItem())||isWard(p.getOffhandItem());}
    private static boolean isWard(ItemStack stack){return EdenAppleItem.isApple(stack)&&EdenAppleItem.mode(stack)==EdenMode.AEGIS;}
    private static boolean valid(Ward w){return w.owner.isAlive()&&w.owner.level()==w.level&&w.level.players().contains(w.owner)&&holdingShield(w.owner)&&w.owner.isShiftKeyDown()&&!w.owner.isSpectator();}
    private static void closeWard(Ward w){
        shieldState(w,AegisStatePayload.CLOSE);
        if(w.owner.isAlive()&&w.owner.level()==w.level&&w.level.players().contains(w.owner))
            Fx.sound(w.level,w.owner.position(),OrbitalSounds.AEGIS_CLOSE,.6f,1f);
    }
    private static void shieldState(Ward w,int event){
        int active=event==AegisStatePayload.CLOSE?0:1;
        var payload=new AegisStatePayload(w.owner.getId(),active,event);
        for(ServerPlayer p:w.level.players())
            if((p==w.owner||p.distanceToSqr(w.owner.position())<=96.*96.)&&ServerPlayNetworking.canSend(p,AegisStatePayload.TYPE))
                ServerPlayNetworking.send(p,payload);
    }
    static void tick(MinecraftServer server){
        // Drop invalid wards first, including an old world/player instance.
        // No duration or capacity counter; holding sneak is the entire lifetime.
        var expired=WARDS.values().iterator();
        while(expired.hasNext()){
            Ward w=expired.next();
            if(!valid(w)){closeWard(w);expired.remove();}
        }
        for(ServerPlayer p:server.getPlayerList().getPlayers()){
            if(!p.isAlive()||p.isSpectator()||!p.isShiftKeyDown()||!holdingShield(p))continue;
            if(!WARDS.containsKey(p.getUUID())){
                Ward ward=new Ward(p.level(),p);
                WARDS.put(p.getUUID(),ward);
                shieldState(ward,AegisStatePayload.OPEN);
                Fx.sound(ward.level,p.position(),OrbitalSounds.AEGIS_OPEN,.84f,1f);
            }
        }
        FLIGHTS.removeIf(f->{
            if(!f.owner.isAlive()||f.owner.level()!=f.level||!f.level.players().contains(f.owner)){
                visual(f.level,f.id,DivineVisualPayload.CANCEL,f.position,f.position);return true;
            }
            Vec3 end=f.position.add(f.direction.scale(Math.min(f.remaining,f.speed)));
            var terrain=f.level.clip(new ClipContext(f.position,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,f.owner));
            boolean blocked=terrain.getType()==HitResult.Type.BLOCK;
            if(blocked)end=terrain.getLocation();
            Mob mob=firstMob(f.level,f.position,end,.18);
            if(mob!=null){
                Vec3 hit=mob.getBoundingBox().getCenter();
                visual(f.level,f.id,DivineVisualPayload.IMPACT,f.position,hit);
                mob.push(-f.direction.x*.8,.38,-f.direction.z*.8);
                damage(f.level,mob,f.damage);
                Fx.sound(f.level,hit,OrbitalSounds.BOW_HIT,.78f,1f);return true;
            }
            f.remaining-=f.position.distanceTo(end);
            boolean finished=blocked||f.remaining<=.001;
            visual(f.level,f.id,finished?DivineVisualPayload.IMPACT:DivineVisualPayload.FLIGHT,f.position,end);
            f.position=end;
            if(blocked){Fx.sound(f.level,end,OrbitalSounds.BOW_HIT,.65f,1f);}
            return finished;
        });
        var it=WARDS.values().iterator();
        while(it.hasNext()){
            Ward w=it.next();
            if(!valid(w)){closeWard(w);it.remove();continue;}
            if(++w.heartbeat>=DivineBalance.SHIELD_HEARTBEAT_TICKS){
                w.heartbeat=0;
                shieldState(w,AegisStatePayload.UPDATE);
            }
        }
    }
    private static int pack(double x){return (int)Math.round(x*32);}
    private static void visual(ServerLevel level,int id,int kind,Vec3 from,Vec3 to){
        visual(level,id,kind,from,to,0);
    }
    private static void visual(ServerLevel level,int id,int kind,Vec3 from,Vec3 to,int ownerId){
        var payload=new DivineVisualPayload((id<<3)|kind,pack(from.x),pack(from.y),pack(from.z),pack(to.x),pack(to.y),pack(to.z),ownerId);
        for(ServerPlayer p:level.players())if(Math.min(p.distanceToSqr(from),p.distanceToSqr(to))<=128.*128.&&ServerPlayNetworking.canSend(p,DivineVisualPayload.TYPE))
            ServerPlayNetworking.send(p,payload);
    }
    static void clear(){FLIGHTS.clear();WARDS.clear();}
    private DivineArsenal(){}
}
