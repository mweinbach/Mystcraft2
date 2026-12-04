package dev.icbm.port.client;

import dev.icbm.port.effects.BlastEffects;
import dev.icbm.port.payload.PayloadType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.resource.ResourceType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

/** Client presentation shared by all delivery forms. */
public final class BlastEffectsClient {
  private static final ArrayDeque<Effect> ACTIVE = new ArrayDeque<>();
  private static final ArrayList<Effect> VISIBLE = new ArrayList<>();
  private static ClientWorld lastWorld;

  private BlastEffectsClient() {}

  public static void register() {
    MushroomCloudRenderer.register();
    ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
        .registerReloadListener(new PayloadVisuals());
    ClientPlayNetworking.registerGlobalReceiver(
        BlastEffects.DETONATION,
        (client, handler, packet, response) -> {
          PayloadType type = packet.readEnumConstant(PayloadType.class);
          Vec3d position = new Vec3d(packet.readDouble(), packet.readDouble(), packet.readDouble());
          float radius = packet.readFloat();
          client.execute(
              () -> {
                if (client.world == null || !Float.isFinite(radius)) return;
                if (client.world != lastWorld) ACTIVE.clear();
                lastWorld = client.world;
                if (ACTIVE.size() >= 12) ACTIVE.removeFirst();
                ACTIVE.addLast(new Effect(position, type, Math.max(1, Math.min(80, radius))));
                sound(client.world, position, type);
              });
        });
    WorldRenderEvents.AFTER_ENTITIES.register(
        context -> {
          if (context.world() != lastWorld) return;
          // Composite translucent volumes back to front. Preserve insertion order in ACTIVE
          // so the oldest effect still expires first when the queue fills.
          for (Effect effect : ACTIVE) {
            if (effect.cloud != null) {
              effect.hearWave(context.world(), context.camera().getPos(), context.tickDelta());
              VISIBLE.add(effect);
            }
          }
          if (VISIBLE.size() > 1) {
            Vec3d eye = context.camera().getPos();
            VISIBLE.sort(Comparator.comparingDouble(e -> -e.center.squaredDistanceTo(eye)));
          }
          for (Effect effect : VISIBLE) {
            MushroomCloudRenderer.render(context, effect.center, effect.cloud, effect.age);
          }
          VISIBLE.clear();
        });
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, client) -> {
          ACTIVE.clear();
          lastWorld = null;
        });
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> {
          if (client.world == null || client.world != lastWorld) {
            ACTIVE.clear();
            lastWorld = client.world;
            return;
          }
          // Every effect has a fixed particle count per tick and a finite lifetime.
          if (!client.isPaused()) ACTIVE.removeIf(effect -> effect.tick(client.world));
        });
  }

  public static void sampleCameraShake(
      ClientWorld world, Vec3d eye, float tickDelta, BlastCameraShake shake) {
    if (world != lastWorld) return;
    for (Effect effect : ACTIVE) {
      if (effect.cloud != null) shake.add(effect.center.distanceTo(eye), effect.age + tickDelta);
    }
  }

  private static void sound(ClientWorld world, Vec3d position, PayloadType type) {
    PayloadVisuals.Profile profile = PayloadVisuals.get(type);
    if (profile.shape() == PayloadVisuals.Shape.MUSHROOM) return;
    world.playSound(
        position.x,
        position.y,
        position.z,
        soundEvent(profile.sound()),
        SoundCategory.BLOCKS,
        type.tier() >= 3 ? 3f : 1.8f,
        profile.shape() == PayloadVisuals.Shape.VORTEX ? .45f : .75f,
        false);
  }

  private static SoundEvent soundEvent(PayloadVisuals.Sound sound) {
    return switch (sound) {
      case SONIC_BOOM -> SoundEvents.ENTITY_WARDEN_SONIC_BOOM;
      case ANCHOR -> SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE;
      case TELEPORT -> SoundEvents.ENTITY_ENDERMAN_TELEPORT;
      case TWINKLE -> SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE;
      case FIRECHARGE -> SoundEvents.ITEM_FIRECHARGE_USE;
      case GLASS -> SoundEvents.BLOCK_GLASS_BREAK;
      case EXPLODE -> SoundEvents.ENTITY_GENERIC_EXPLODE;
    };
  }

  private static ParticleEffect particle(PayloadVisuals.Particle kind) {
    return switch (kind) {
      case FLAME -> ParticleTypes.FLAME;
      case SMOKE -> ParticleTypes.SMOKE;
      case SNOWFLAKE -> ParticleTypes.SNOWFLAKE;
      case REVERSE_PORTAL -> ParticleTypes.REVERSE_PORTAL;
      case ELECTRIC_SPARK -> ParticleTypes.ELECTRIC_SPARK;
      case SNEEZE -> ParticleTypes.SNEEZE;
      case END_ROD -> ParticleTypes.END_ROD;
      case PORTAL -> ParticleTypes.PORTAL;
    };
  }

  private static final class Effect {
    private final Vec3d center;
    private final PayloadType type;
    private final double radius;
    private final DustParticleEffect dust;
    private final MushroomCloud cloud;
    private final CloudSound cloudSound;
    private int age;

    private Effect(Vec3d center, PayloadType type, double radius) {
      this.center = center;
      this.type = type;
      this.radius = Math.min(32, Math.max(3, radius));
      PayloadVisuals.Profile profile = PayloadVisuals.get(type);
      cloud = profile.shape() == PayloadVisuals.Shape.MUSHROOM
          ? new MushroomCloud(radius, center.hashCode()) : null;
      cloudSound = cloud == null ? null : new CloudSound();
      dust = new DustParticleEffect(profile.color(), type.tier() >= 3 ? 2.5f : 1.5f);
    }

    private void hearWave(ClientWorld world, Vec3d eye, float tickDelta) {
      CloudSound.Cue cue = cloudSound.poll(center.distanceTo(eye), age + tickDelta);
      if (cue == null) return;
      SoundEvent event = switch (cue.mix()) {
        case NEAR -> BlastEffects.CLOUD_RUMBLE;
        case MIDDLE -> BlastEffects.CLOUD_MIDDLE;
        case DISTANT -> BlastEffects.CLOUD_DISTANT;
      };
      // Already delayed by the moving front. Minecraft still handles panning and attenuation.
      world.playSound(center.x, center.y, center.z, event, SoundCategory.BLOCKS, .92f, cue.pitch(), false);
    }

    private boolean tick(ClientWorld world) {
      PayloadVisuals.Profile profile = PayloadVisuals.get(type);
      if (cloud != null) return ++age >= MushroomCloud.LIFETIME;
      if (++age > 40) return true;
      if (age <= 22) ring(world);
      if (age <= 16) extra(world, profile);
      return false;
    }

    private void ring(ClientWorld world) {
      double reach = radius * age / 22;
      for (int i = 0; i < 20; i++) {
        double angle = i * Math.PI * 2 / 20 + age * .11;
        world.addParticle(
            dust,
            center.x + Math.cos(angle) * reach,
            center.y + .15 + Math.sin(age * .12) * .2,
            center.z + Math.sin(angle) * reach,
            0,
            .015,
            0);
      }
    }

    private void extra(ClientWorld world, PayloadVisuals.Profile profile) {
      ParticleEffect kind = particle(profile.particle());
      for (int i = 0; i < 6; i++) {
        double angle = world.random.nextDouble() * Math.PI * 2;
        double reach =
            switch (profile.shape()) {
              case VORTEX -> radius * (1 - age / 18.0);
              case COLUMN, SPARK -> Math.min(6, radius) * (.3 + world.random.nextDouble() * .7);
              default -> world.random.nextDouble() * Math.min(5, radius);
            };
        double y =
            switch (profile.shape()) {
              case COLUMN -> center.y + age * .45 + world.random.nextDouble();
              case SPARK -> center.y + world.random.nextDouble() * 4;
              case CLOUD -> center.y + age * .15;
              default -> center.y + world.random.nextDouble() * 2;
            };
        Vec3f motion = motion(profile.shape(), angle);
        var effect = profile.shape() == PayloadVisuals.Shape.PRISMATIC ? randomDust(world) : kind;
        world.addParticle(
            effect,
            center.x + Math.cos(angle) * reach,
            y,
            center.z + Math.sin(angle) * reach,
            motion.getX(),
            motion.getY(),
            motion.getZ());
      }
    }

    private Vec3f motion(PayloadVisuals.Shape shape, double angle) {
      return switch (shape) {
        case VORTEX -> new Vec3f((float) (-Math.cos(angle) * .12), .02f, (float) (-Math.sin(angle) * .12));
        case COLUMN -> new Vec3f(0, .12f, 0);
        case CLOUD -> new Vec3f(0, .04f, 0);
        case RING -> new Vec3f(0, 0, 0);
        default -> new Vec3f((float) (Math.cos(angle) * .08), .1f, (float) (Math.sin(angle) * .08));
      };
    }

    private DustParticleEffect randomDust(ClientWorld world) {
      return new DustParticleEffect(
          new Vec3f(world.random.nextFloat(), world.random.nextFloat(), world.random.nextFloat()), 1.6f);
    }
  }
}
