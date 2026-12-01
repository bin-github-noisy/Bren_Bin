package nl.sniffiandros.bren.common.registry.custom.types;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import nl.sniffiandros.bren.common.entity.IGunUser;
import nl.sniffiandros.bren.common.registry.SoundReg;
import nl.sniffiandros.bren.common.registry.custom.PoseType;
import nl.sniffiandros.bren.common.utils.GunHelper;

public class RevolverItem extends BulletOnlyGun {
    // 修改构造函数，接收Item.Settings参数
    public RevolverItem(Item.Properties settings) {
        super(settings);
    }

    @Override
    public int reloadSpeed() {
        return 6;
    }

    @Override
    public PoseType holdingPose() {
        return PoseType.REVOLVER;
    }

    @Override
    protected void afterInserted(ItemStack stack, LivingEntity player) {
        player.level().playSound(null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundReg.ITEM_REVOLVER_RELOAD,
                SoundSource.PLAYERS, 1.0F, 1.0F - (player.getRandom().nextFloat() - 0.5F) / 4);
    }

    @Override
    public boolean applyCustomMatrix(LivingEntity entity, GunHelper.GunStates state, PoseStack matrices, ItemStack stack, float cooldownProgress, boolean leftHanded) {
        if (matrices == null) {
            return false;
        }

        if (entity instanceof IGunUser gunUser && cooldownProgress > 0) {

            boolean reloading = gunUser.bren_1_21_1$getGunState().equals(GunHelper.GunStates.RELOADING);

            float sin = (float) Math.sin((cooldownProgress * 2 - 0.5) * Math.PI) * 0.5F + 0.5F;

            // 反射判断第一人称视角（当前26.3签名无ModelTransformationMode参数，1.20.1使用renderMode.isFirstPerson()）
            boolean firstPerson = false;
            try {
                Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft");
                Object client = minecraftClass.getMethod("getInstance").invoke(null);
                if (client != null) {
                    Object options = minecraftClass.getField("options").get(client);
                    Object cameraType = options.getClass().getMethod("getCameraType").invoke(options);
                    firstPerson = (Boolean) cameraType.getClass().getMethod("isFirstPerson").invoke(cameraType);
                }
            } catch (Exception ignored) {
                // 非客户端线程下忽略
            }

            if (firstPerson) {
                matrices.translate(0, 0.2, 0);
            }

            matrices.translate(0, (reloading ? sin / 2 : 0), 0);

            matrices.rotateDegrees(Axis.ZN, (leftHanded ? 90 + 25 : 65 +
                    (reloading && !firstPerson ? sin * 180 : 0)));
            matrices.rotate(Axis.XN, cooldownProgress * 15);
        }

        return true;
    }

    // 移除旧的构造函数，保留其他方法
}