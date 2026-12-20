package dev.hollowfrost;

import dev.hollowfrost.world.*;
import dev.hollowfrost.world.gen.*;
import dev.hollowfrost.world.layout.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.*;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.*;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(HollowFrost.MOD_ID)
public class HollowFrost {
    public static final String MOD_ID="hollowfrost";
    public HollowFrost(IEventBus bus){
        dev.hollowfrost.light.Searchlight.register(bus);
        dev.hollowfrost.vehicle.HalfTrack.register(bus);
        var generators=DeferredRegister.create(Registries.CHUNK_GENERATOR,MOD_ID);
        generators.register("ruined_world",()->HollowChunkGenerator.CODEC);
        generators.register(bus);
        var kinds=DeferredRegister.create(Registries.STRUCTURE_TYPE,MOD_ID);
        kinds.register("landmark",()->Landmark.TYPE);
        kinds.register(bus);
        var biomes=DeferredRegister.create(Registries.BIOME_SOURCE,MOD_ID);
        biomes.register("hollow_biomes",()->HollowBiomeSource.CODEC);
        biomes.register(bus);
        IEventBus game=NeoForge.EVENT_BUS;
        game.addListener(this::spawn);
        game.addListener(Kettenrad::board);
        game.addListener(this::tick);
        game.addListener(this::restrictMobs);
        game.addListener(this::drops);
        game.addListener(this::fish);
        game.addListener(this::crops);
        game.addListener(this::fertilize);
        bus.addListener(Cable::register);
        game.addListener(LineRuins::onSent);
        game.addListener(LiftWorks::onLoad);
        game.addListener(LiftWorks::onUnload);
    }
    public static HollowChunkGenerator generator(LevelAccessor l){
        return l instanceof ServerLevel sl && sl.dimension()==Level.OVERWORLD &&
            sl.getChunkSource().getGenerator() instanceof HollowChunkGenerator g ? g:null;
    }
    private void spawn(LevelEvent.CreateSpawnPosition e){
        var g=generator(e.getLevel());
        if(g==null)return;
        ServerLevel level=(ServerLevel)e.getLevel();
        var pos=new ShelterPainter(g.map()).spawnPosition();
        e.getSettings().setSpawn(pos,0);
        Kettenrad.schedule(level);
        level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0,level.getServer());
        e.setCanceled(true);
    }
    private void tick(LevelTickEvent.Post e){
        var g=generator(e.getLevel());
        if(g==null)return;
        ServerLevel level=(ServerLevel)e.getLevel();
        LiftWorks.tick(level,g.map());
        Kettenrad.tick(level,g.cfg.base());
        if(!level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE))return;
        int snow=g.cfg.snowTicks(),clear=g.cfg.clearTicks();
        long cycle=snow+clear;
        long t=level.getGameTime()%cycle;
        if(t==1 || t==clear || level.getGameTime()==0) {
            if(t<clear)level.setWeatherParameters((int)(clear-t),0,false,false);
            else level.setWeatherParameters(0,snow,true, g.map().noise().hash01((int)(level.getGameTime()/cycle),0,308)<.18);
        }
    }
    private void restrictMobs(EntityJoinLevelEvent e){
        if(e.loadedFromDisk() || generator(e.getLevel())==null || !(e.getEntity() instanceof Mob m) || m instanceof AbstractFish)return;
        MobSpawnType reason=m.getSpawnType();
        if(reason==null || reason==MobSpawnType.NATURAL || reason==MobSpawnType.CHUNK_GENERATION ||
            reason==MobSpawnType.PATROL || reason==MobSpawnType.EVENT || reason==MobSpawnType.REINFORCEMENT ||
            reason==MobSpawnType.JOCKEY || reason==MobSpawnType.STRUCTURE || reason==MobSpawnType.TRIGGERED)
            e.setCanceled(true);
    }
    private void drops(LivingDropsEvent e){
        if(generator(e.getEntity().level())!=null && e.getEntity() instanceof AbstractFish)e.setCanceled(true);
    }
    private void fish(ItemFishedEvent e){
        if(generator(e.getEntity().level())!=null)e.setCanceled(true);
    }
    private void fertilize(net.neoforged.neoforge.event.entity.player.BonemealEvent e){
        if(generator(e.getLevel())!=null)e.setCanceled(true);
    }
    private void crops(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre e){
        if(generator(e.getLevel())!=null)e.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.DO_NOT_GROW);
    }
}
