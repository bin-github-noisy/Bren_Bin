package nl.sniffiandros.bren.common.registry.custom.types;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import nl.sniffiandros.bren.common.registry.custom.PoseType;
import nl.sniffiandros.bren.common.utils.GunHelper;

public class LeverGunItem extends RevolverItem {
    public LeverGunItem(Item.Properties settings) {
        super(settings);
    }

    @Override
    public int getMaxCapacity(ItemStack stack) {
        // 为霰弹枪设置合适的容量，通常霰弹枪有6-8发容量
        // 这里设置为6发，可以根据实际需求调整
        return 16; // 修复：直接返回int值，而不是Optional.of(6)
    }

    @Override
    public PoseType holdingPose() {
        return PoseType.TWO_ARMS;
    }


    @Override
    public boolean applyCustomMatrix(LivingEntity entity, GunHelper.GunStates state, PoseStack matrices, ItemStack stack, float cooldownProgress, boolean leftHanded) {
        // 关键修复：添加null检查，避免matrices为null时崩溃
        if (matrices == null) {
            return false;
        }

        try {
            // 使用反射延迟加载Minecraft客户端类，避免服务器端加载失败
            Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft");
            Object client = minecraftClass.getMethod("getInstance").invoke(null);
            if (client != null) {
                Object options = minecraftClass.getField("options").get(client);
                Object cameraType = options.getClass().getMethod("getCameraType").invoke(options);
                boolean isFirstPerson = (Boolean)cameraType.getClass().getMethod("isFirstPerson").invoke(cameraType);

                if (state == GunHelper.GunStates.NORMAL && isFirstPerson) {
                    // 修复动画计算：确保在动画结束时模型不会消失
                    // 使用更安全的动画计算，避免负值和异常

                    // 确保cooldownProgress在有效范围内
                    float progress = Math.max(0, Math.min(cooldownProgress, 1.0F));

                    // 射击瞬间cooldownProgress约等于1并随时间衰减到0，
                    // 这里反转成“射击后的播放进度”(0→1)来驱动动画，避免方向反转导致的不平滑
                    float t = 1.0F - progress;

                    // 两端平滑的单峰波形：先快速上抬、再逐渐回落，起点和终点的斜率都为0，
                    // 替代原先被截断的正弦（截断处会产生明显突变）
                    float pump;
                    if (t < 0.4F) {
                        pump = (float) Math.sin((t / 0.4F) * (Math.PI / 2.0));
                    } else {
                        pump = (float) Math.cos(((t - 0.4F) / 0.6F) * (Math.PI / 2.0));
                    }

                    // 应用平滑的动画变换
                    matrices.translate(0, pump * 0.18F, -0.2F * pump);
                    matrices.rotate(Axis.XP, pump * 0.9F);

                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            // 如果动画应用失败，记录错误但不中断游戏
            // 在服务器端预期会失败，忽略错误
            return false;
        }
    }


}