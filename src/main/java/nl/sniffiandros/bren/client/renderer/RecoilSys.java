package nl.sniffiandros.bren.client.renderer;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public class RecoilSys {

    private static float cameraRecoil = 0;
    private static float sideRecoil = 0;
    private static int cameraRecoilProgress = 0;
    private static int lastCameraRecoilProgress = 0;

    // 上一渲染帧实际施加到玩家视角的偏移，用于帧间回描，避免累计误差
    private static float appliedPitchOffset = 0;
    private static float appliedYawOffset = 0;

    // 添加一个常量来控制枪口上抬的额外角度
    private static final float MUZZLE_LIFT_MULTIPLIER = 1.2f; // 增加20%的上抬角度
    // 后坐力持续的整tick帧数，配合渲染帧插值平滑衰减
    private static final int RECOIL_DURATION_TICKS = 2;

    public static void shotEvent(Player player, float cam_recoil) {
        cameraRecoil = cam_recoil;
        sideRecoil = (player.getRandom().nextFloat() - .5F) / 2;
        cameraRecoilProgress = RECOIL_DURATION_TICKS;
        lastCameraRecoilProgress = RECOIL_DURATION_TICKS;
    }

    public static void render(Minecraft client, float tickDelta) {
        Player player = client.player;

        if (player == null) { return;}

        // 后坐力已结束：复位残留偏移，避免视角永久偏移
        if (lastCameraRecoilProgress == 0 && cameraRecoilProgress == 0) {
            if (appliedPitchOffset != 0 || appliedYawOffset != 0) {
                player.setXRot(player.getXRot() + appliedPitchOffset);
                player.setYRot(player.getYRot() + appliedYawOffset);
                appliedPitchOffset = 0;
                appliedYawOffset = 0;
            }
            return;
        }

        // 回描上一帧施加的偏移，再基于当前原始视角应用本帧插值后的偏移
        if (appliedPitchOffset != 0 || appliedYawOffset != 0) {
            player.setXRot(player.getXRot() + appliedPitchOffset);
            player.setYRot(player.getYRot() + appliedYawOffset);
        }

        // 双缓冲整tick状态，按渲染帧部分刻值插值，消除20Hz整数刻跳变
        float progress = Mth.lerp(tickDelta, (float) lastCameraRecoilProgress, (float) cameraRecoilProgress);
        float strength = Mth.clamp(progress / RECOIL_DURATION_TICKS, 0.0F, 1.0F);

        float pitch = player.getXRot();
        float yaw = player.getYRot();

        float pitchOffset = strength * cameraRecoil * MUZZLE_LIFT_MULTIPLIER;
        float yawOffset = pitchOffset * sideRecoil;
        if (Float.isNaN(pitchOffset)) { pitchOffset = 0; }
        if (Float.isNaN(yawOffset)) { yawOffset = 0; }

        appliedPitchOffset = pitchOffset;
        appliedYawOffset = yawOffset;

        player.setXRot(pitch - pitchOffset);
        player.setYRot(yaw - yawOffset);
    }

    public static void tick(Minecraft client) {
        // 仅更新双缓冲状态，实际视角偏移由渲染帧回调 render(client, tickDelta) 应用
        lastCameraRecoilProgress = cameraRecoilProgress;
        cameraRecoilProgress = Math.max(0, cameraRecoilProgress - 1);

        if (cameraRecoilProgress == 0 && lastCameraRecoilProgress == 0) {
            cameraRecoil = 0;
            sideRecoil = 0;
        }
    }

    public static void registerRenderCallback() {
        // 已改由 GameRendererMixin 在渲染帧回调中调用 RecoilSys.render，无需在此注册
    }
}