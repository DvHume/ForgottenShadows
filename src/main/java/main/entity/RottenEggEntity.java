package main.entity;

import main.init.ModEntities;
import main.init.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.merchant.villager.VillagerEntity;
import net.minecraft.entity.projectile.ProjectileItemEntity;
import net.minecraft.item.Item;
import net.minecraft.network.IPacket;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;

public class RottenEggEntity extends ProjectileItemEntity {

    private static final float VILLAGER_FATAL = 1000.0f;

    public RottenEggEntity(EntityType<? extends RottenEggEntity> type, World world) {
        super(type, world);
    }

    public RottenEggEntity(World world, LivingEntity thrower) {
        super(ModEntities.ROTTEN_EGG.get(), thrower, world);
    }

    @Override
    public IPacket<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.ROTTEN_EGG.get();
    }

    @Override
    protected void onHitEntity(EntityRayTraceResult result) {
        super.onHitEntity(result);

        if (!level.isClientSide) {
            if (result.getEntity() instanceof VillagerEntity) {
                result.getEntity().hurt(DamageSource.thrown(this, getOwner()), VILLAGER_FATAL);
            } else if (result.getEntity() instanceof LivingEntity) {
                result.getEntity().hurt(DamageSource.thrown(this, getOwner()), 0.0f);
            }
        }
    }

    @Override
    protected void onHit(RayTraceResult result) {
        super.onHit(result);
        if (!level.isClientSide) {
            this.remove();
        }
    }
}