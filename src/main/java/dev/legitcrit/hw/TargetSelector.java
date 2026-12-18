package dev.legitcrit.hw;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class TargetSelector {

    private static final MinecraftClient MC = MinecraftClient.getInstance();

    public static Entity select(ClientPlayerEntity me) {
        Vec3d eye = me.getEyePos();
        Vec3d look = me.getRotationVec(1.0f);
        Entity best = null;
        double bestDot = 0.985;
        double reach = Humanizer.getReach();

        for (Entity e : MC.world.getEntities()) {
            if (e == me) continue;
            if (!(e instanceof PlayerEntity)) continue;
            if (!(e instanceof LivingEntity le) || !le.isAlive()) continue;
            if (isTeammate(me, (PlayerEntity) e)) continue;

            Vec3d center = e.getPos().add(0, e.getHeight() * 0.5, 0);
            Vec3d toTarget = center.subtract(eye);
            double dist = toTarget.length();
            if (dist > reach) continue;
            if (dist < 0.1) continue;

            double dot = toTarget.normalize().dotProduct(look);
            if (dot < bestDot) continue;

            // Точка на луче взгляда на расстоянии до цели должна лежать в хитбоксе.
            Vec3d hitPoint = eye.add(look.multiply(dist));
            Box box = e.getBoundingBox().expand(0.05);
            if (!box.contains(hitPoint)) continue;

            HitResult hit = MC.world.raycast(new RaycastContext(
                    eye, center,
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, me));
            if (hit.getType() != HitResult.Type.MISS) continue;

            bestDot = dot;
            best = e;
        }
        return best;
    }

    private static boolean isTeammate(PlayerEntity me, PlayerEntity other) {
        try {
            Scoreboard sb = MC.world.getScoreboard();
            Team t1 = sb.getScoreHolderTeam(me.getNameForScoreboard());
            Team t2 = sb.getScoreHolderTeam(other.getNameForScoreboard());
            return t1 != null && t1 == t2;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
