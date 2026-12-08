package com.example.orbitalcannon;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Unified relic. Existing ability engines remain authoritative. */
public final class EdenAppleItem extends Item implements GeoItem {
    private static DataComponentType<Integer> MODE;
    private static Supplier<GeoRenderProvider> provider=()->GeoRenderProvider.DEFAULT;
    private static final RawAnimation IDLE=RawAnimation.begin().thenLoop("eden.idle");
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private EdenAppleItem(Properties p){super(p);GeoItem.registerSyncedAnimatable(this);}
    static EdenAppleItem register(){
        MODE=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.fromNamespaceAndPath("orbitalcannon","eden_mode"),
            DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        var key=ResourceKey.create(Registries.ITEM,Identifier.fromNamespaceAndPath("orbitalcannon","eden_apple"));
        return Registry.register(BuiltInRegistries.ITEM,key,new EdenAppleItem(new Properties().setId(key).stacksTo(1).rarity(Rarity.EPIC).component(MODE,0)));
    }
    public static boolean isApple(ItemStack stack){return stack.getItem() instanceof EdenAppleItem;}
    public static EdenMode mode(ItemStack stack){return isApple(stack)&&MODE!=null?EdenMode.fromId(stack.getOrDefault(MODE,0)):EdenMode.SERAPH;}
    static boolean select(ServerPlayer player,int id){
        ItemStack stack=player.getMainHandItem();
        if(!EdenMode.valid(id)||!player.isAlive()||player.isSpectator()||player.isUsingItem()||!isApple(stack))return false;
        stack.set(MODE,id);
        ((EdenAppleItem)stack.getItem()).animate(player,stack,"switch");
        return true;
    }
    static boolean attack(ServerLevel level,ServerPlayer player,ItemStack stack){
        if(!isApple(stack)||!player.isAlive()||player.isSpectator()||player.isUsingItem())return false;
        boolean ok=switch(mode(stack)){
            case SERAPH->DivineArsenal.cast(level,player,DivineArsenal.Kind.BLADE);
            case JUDGEMENT->CelestialArsenal.cast(level,player,CelestialArsenal.Kind.JUDGEMENT);
            case REVENANT->DivineArsenal.cast(level,player,DivineArsenal.Kind.SCYTHE);
            default->false;
        };
        if(ok)((EdenAppleItem)stack.getItem()).animate(player,stack,"attack");
        return ok;
    }
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(player.isSpectator())return InteractionResult.PASS;
        ItemStack stack=player.getItemInHand(hand);
        EdenMode mode=mode(stack);
        if(mode==EdenMode.HORIZON){
            player.startUsingItem(hand);
            if(player instanceof ServerPlayer p)animate(p,stack,"charge");
            return InteractionResult.CONSUME;
        }
        CelestialArsenal.Kind kind=switch(mode){
            case HALO->CelestialArsenal.Kind.HALO;
            case CHERUB->CelestialArsenal.Kind.CHERUB;
            case CHOIR->CelestialArsenal.Kind.CHOIR;
            default->null;
        };
        if(kind==null)return InteractionResult.PASS;
        if(level instanceof ServerLevel server&&player instanceof ServerPlayer p){
            if(!CelestialArsenal.cast(server,p,kind))return InteractionResult.FAIL;
            animate(p,stack,"attack");
        }
        return InteractionResult.SUCCESS;
    }
    @Override public int getUseDuration(ItemStack stack,LivingEntity user){return mode(stack)==EdenMode.HORIZON?72000:0;}
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack){return ItemUseAnimation.NONE;}
    @Override public boolean releaseUsing(ItemStack stack,Level level,LivingEntity entity,int remainingTime){
        if(mode(stack)!=EdenMode.HORIZON)return false;
        double power=DivineBalance.bowPower(72000-remainingTime);
        if(level instanceof ServerLevel server&&entity instanceof ServerPlayer p){
            stopTriggeredAnim(p,GeoItem.getOrAssignId(stack,server),"eden","charge");
            if(power<.1||!p.isAlive()||p.isSpectator())return false;
            boolean ok=DivineArsenal.fireBow(server,p,p.getLookAngle().normalize(),power);
            if(ok)animate(p,stack,"attack");
            return ok;
        }
        return power>=.1&&entity instanceof Player;
    }
    void animate(ServerPlayer player,ItemStack stack,String animation){
        triggerAnim(player,GeoItem.getOrAssignId(stack,player.level()),"eden",animation);
    }
    public static void setRenderProvider(Supplier<GeoRenderProvider> factory){provider=factory;}
    @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer){consumer.accept(provider.get());}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new AnimationController<EdenAppleItem>("eden",3,test->test.setAndContinue(IDLE))
            .triggerableAnim("switch",RawAnimation.begin().thenPlay("eden.switch"))
            .triggerableAnim("attack",RawAnimation.begin().thenPlay("eden.attack"))
            .triggerableAnim("charge",RawAnimation.begin().thenLoop("eden.charge")));
    }
}
