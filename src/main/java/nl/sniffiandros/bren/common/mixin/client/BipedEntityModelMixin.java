package nl.sniffiandros.bren.common.mixin.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import nl.sniffiandros.bren.client.GunAnimationSystem;
import nl.sniffiandros.bren.common.entity.IGunUser;
import nl.sniffiandros.bren.common.registry.custom.types.GunItem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value= EnvType.CLIENT)
@Mixin(HumanoidModel.class)
public abstract class BipedEntityModelMixin<T extends LivingEntity> implements ArmedModel, HeadedModel {

    @Shadow public abstract ModelPart getHead();

    @Shadow @Final public ModelPart leftArm;

    @Shadow @Final public ModelPart rightArm;

    @Shadow @Final public ModelPart hat;

    @Shadow @Final public ModelPart leftLeg;

    @Shadow @Final public ModelPart rightLeg;

    @Shadow @Final public ModelPart body;

    // 修复注入点：使用新的渲染状态参数
    @Inject(at = @At("RETURN"), method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V")
    private void angles(HumanoidRenderState state, CallbackInfo info) {
        // 快速失败：只有当前渲染的模型确实持有枪械时才继续，
        // 避免对场景中所有不持枪的人形生物重复执行动画逻辑
        ItemStack mainHandItem = state.getMainHandItemStack();
        if (mainHandItem.isEmpty() || !(mainHandItem.getItem() instanceof GunItem)) {
            return;
        }

        // 通过客户端获取当前渲染的实体
        Minecraft client = Minecraft.getInstance();
        if (client.getCameraEntity() instanceof Player player && player instanceof IGunUser) {
            // 使用渲染帧的部分刻值插值冷却进度，消除20Hz整数刻动画跳变
            float tickDelta = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);

            // 使用新的动画系统应用动画，同时同步头部和帽子
            GunAnimationSystem.applyGunAnimation(
                this.leftArm, this.rightArm, this.getHead(), this.hat,
                state, player, tickDelta
            );
        }
    }
}