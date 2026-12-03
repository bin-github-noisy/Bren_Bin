package nl.sniffiandros.bren.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import nl.sniffiandros.bren.common.entity.IGunUser;
import nl.sniffiandros.bren.common.registry.custom.types.GunItem;
import nl.sniffiandros.bren.common.utils.GunHelper;

/**
 * 适配Minecraft 1.21.6新渲染系统的枪械动画系统
 */
public class GunAnimationSystem {

    /**
     * 应用枪械动画到模型部件 - 适配1.21.6渲染系统
     *
     * @param tickDelta 渲染帧的部分刻插值，用于平滑冷却进度动画，避免20Hz整数刻跳变
     */
    public static void applyGunAnimation(ModelPart leftArm, ModelPart rightArm, ModelPart head,
                                        HumanoidRenderState state, LivingEntity entity, float tickDelta) {
        if (entity instanceof IGunUser gunUser && entity instanceof Player player) {
            ItemStack mainHandItem = player.getMainHandItem();

            if (!mainHandItem.isEmpty() && mainHandItem.getItem() instanceof GunItem gunItem) {
                ItemCooldowns cooldownManager = player.getCooldowns();
                float cooldownProgress = cooldownManager.getCooldownPercent(mainHandItem, tickDelta);

                GunHelper.GunStates gunState = gunUser.bren_1_21_1$getGunState();
                int gunTicks = gunUser.bren_1_21_1$getGunTicks();

                switch (gunItem.holdingPose()) {
                    case TWO_ARMS ->
                        applyTwoArmsAnimation(leftArm, rightArm, head, entity, cooldownProgress, gunTicks, gunState, tickDelta);
                    case ONE_ARM ->
                        applyOneArmAnimation(leftArm, rightArm, head, entity, cooldownProgress, gunTicks, gunState);
                    case REVOLVER ->
                        applyRevolverAnimation(leftArm, rightArm, head, entity, cooldownProgress, gunTicks, gunState);
                }
            }
        }
    }

    public static void applyGunAnimation(ModelPart leftArm, ModelPart rightArm, ModelPart head, ModelPart hat,
                                        HumanoidRenderState state, LivingEntity entity, float tickDelta) {
        if (entity instanceof IGunUser gunUser && entity instanceof Player player) {
            ItemStack mainHandItem = player.getMainHandItem();

            if (!mainHandItem.isEmpty() && mainHandItem.getItem() instanceof GunItem gunItem) {
                ItemCooldowns cooldownManager = player.getCooldowns();
                float cooldownProgress = cooldownManager.getCooldownPercent(mainHandItem, tickDelta);

                GunHelper.GunStates gunState = gunUser.bren_1_21_1$getGunState();
                int gunTicks = gunUser.bren_1_21_1$getGunTicks();

                switch (gunItem.holdingPose()) {
                    case TWO_ARMS ->
                        applyTwoArmsAnimation(leftArm, rightArm, head, hat, entity, cooldownProgress, gunTicks, gunState, tickDelta);
                    case ONE_ARM ->
                        applyOneArmAnimation(leftArm, rightArm, head, hat, entity, cooldownProgress, gunTicks, gunState);
                    case REVOLVER ->
                        applyRevolverAnimation(leftArm, rightArm, head, hat, entity, cooldownProgress, gunTicks, gunState);
                }
            }
        }
    }

    public static void applyTwoArmsAnimation(ModelPart leftArm, ModelPart rightArm, ModelPart head,
                                             LivingEntity entity, float cooldownProgress, int gunTicks, GunHelper.GunStates gunState) {
        applyTwoArmsAnimation(leftArm, rightArm, head, null, entity, cooldownProgress, gunTicks, gunState, 0.0F);
    }

    public static void applyTwoArmsAnimation(ModelPart leftArm, ModelPart rightArm, ModelPart head,
                                             LivingEntity entity, float cooldownProgress, int gunTicks, GunHelper.GunStates gunState, float tickDelta) {
        applyTwoArmsAnimation(leftArm, rightArm, head, null, entity, cooldownProgress, gunTicks, gunState, tickDelta);
    }

    public static void applyTwoArmsAnimation(ModelPart leftArm, ModelPart rightArm, ModelPart head, ModelPart hat,
                                             LivingEntity entity, float cooldownProgress, int gunTicks, GunHelper.GunStates gunState, float tickDelta) {
        boolean isLeftHanded = entity.getMainArm().equals(HumanoidArm.LEFT);
        ModelPart mainArm = isLeftHanded ? leftArm : rightArm;
        ModelPart secondaryArm = isLeftHanded ? rightArm : leftArm;

        float animationProgress = Math.max(cooldownProgress - 0.15F, 0);
        boolean reloading = gunState.equals(GunHelper.GunStates.RELOADING);
        float kick = 2.5F;

        animationProgress = Math.max(animationProgress - 0.15F, 0);
        // 将整tick的gunTicks按渲染帧插值，避免踢动动画在20Hz整数刻度上跳变
        float gunTicksInterp = Mth.lerp(tickDelta, (float) (gunTicks + 1), (float) gunTicks);
        float f = (gunTicksInterp / 16 + animationProgress) / 2;
        float f1 = (float) (Math.sin(f) / Math.PI) * (kick / 2);

        float l = isLeftHanded ? -1 : 1;

        // 获取实体角度（转换为弧度）
        float p = entity.getXRot() * 0.01745329F;
        float y = entity.getYHeadRot() * 0.01745329F;
        float bodyYaw = entity.getVisualRotationYInDegrees() * 0.01745329F;

        float f2 = f1 * kick / 2;

        float fr = ((float) Math.sin((animationProgress * 2 - 0.5) * Math.PI) * 0.5F + 0.5F);
        float f3 = reloading ? fr / 4 : f2;
        float f4 = reloading ? (isLeftHanded ? -fr / 4 : fr / 4) : f2 * l;

        // 主手臂动画 - 相对于躯干
        mainArm.yRot = isLeftHanded ? (y - bodyYaw) + 0.7853982F : (y - bodyYaw) - 0.7853982F;
        mainArm.xRot = 0.2181662F + p + f3 / 2;
        mainArm.zRot += f4;

        // 副手臂动画 - 相对于躯干
        secondaryArm.xRot = -0.6981317F + p / 3 - f3 / 2 - (reloading ? fr : 0);
        secondaryArm.yRot = (isLeftHanded ? -1.090831F - (y - bodyYaw) : 1.090831F + (y - bodyYaw)) + (p / 2) * l + f3 / 3;

        // 头部动画 - 相对于躯干
        head.yRot = (y - bodyYaw);
        head.xRot = p - f3 / 2;
    }

    public static void applyOneArmAnimation(ModelPart leftArm, ModelPart rightArm, ModelPart head,
                                           LivingEntity entity, float cooldownProgress, int gunTicks, GunHelper.GunStates gunState) {
        applyOneArmAnimation(leftArm, rightArm, head, null, entity, cooldownProgress, gunTicks, gunState);
    }

    public static void applyOneArmAnimation(ModelPart leftArm, ModelPart rightArm, ModelPart head, ModelPart hat,
                                           LivingEntity entity, float cooldownProgress, int gunTicks, GunHelper.GunStates gunState) {
        boolean isLeftHanded = entity.getMainArm().equals(HumanoidArm.LEFT);
        ModelPart arm = isLeftHanded ? leftArm : rightArm;

        float h_pi = 1.570796F;
        float p = entity.getXRot() * 0.01745329F;
        float bodyYaw = entity.getVisualRotationYInDegrees() * 0.01745329F;

        arm.yRot = bodyYaw;
        arm.xRot = p - h_pi;

        head.yRot = 0;
        head.xRot = p;
    }

    public static void applyRevolverAnimation(ModelPart leftArm, ModelPart rightArm, ModelPart head,
                                             LivingEntity entity, float cooldownProgress, int gunTicks, GunHelper.GunStates gunState) {
        applyRevolverAnimation(leftArm, rightArm, head, null, entity, cooldownProgress, gunTicks, gunState);
    }

    public static void applyRevolverAnimation(ModelPart leftArm, ModelPart rightArm, ModelPart head, ModelPart hat,
                                             LivingEntity entity, float cooldownProgress, int gunTicks, GunHelper.GunStates gunState) {
        boolean isLeftHanded = entity.getMainArm().equals(HumanoidArm.LEFT);
        ModelPart arm = isLeftHanded ? leftArm : rightArm;
        boolean reloading = gunState.equals(GunHelper.GunStates.RELOADING);

        float rotationX;
        float rotationY;
        // 直接使用已按渲染帧插值过的冷却进度
        float animationFactor = cooldownProgress;
        float f1 = 1.570796F;

        float sin = reloading ? (float) Math.sin((animationFactor * 2 - 0.5) * Math.PI) * 0.5F + 0.5F : 0;

        rotationY = (float) (Math.cos(animationFactor * 15) * 0.08726646);
        rotationX = (float) (Math.sin(animationFactor * 15) * 0.08726646) - sin;

        float p = entity.getXRot() * 0.01745329F;
        float y = entity.getYHeadRot() * 0.01745329F;
        float bodyYaw = entity.getVisualRotationYInDegrees() * 0.01745329F;

        arm.xRot = p - f1 + rotationX;
        arm.yRot = (y - bodyYaw) + rotationY;

        head.yRot = (y - bodyYaw);
        head.xRot = p - sin;
    }
}