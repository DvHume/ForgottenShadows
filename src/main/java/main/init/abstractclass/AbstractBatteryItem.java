package main.init.abstractclass;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import javax.annotation.Nullable;
import java.util.List;

@SuppressWarnings("all")
public abstract class AbstractBatteryItem extends Item {

    // Max battery capacity in FE
    private final int maxEnergy;
    
    // Сопротивление воде: 0 - нет сопротивления, > 0 - есть
    private final int waterResistance;

    //maxEnergy: Максимальное ко-во энергии, которое может хранить батарея
    public AbstractBatteryItem(Properties properties, int maxEnergy, int waterResistance) {
        super(properties.stacksTo(1));
        this.maxEnergy = maxEnergy;
        this.waterResistance = waterResistance;
    }

    public int getMaxEnergy() { return this.maxEnergy; }

    public int getWaterResistance() { return this.waterResistance; }

    /* Получает текущий заряд батареи
     *
     * По умолчанию имеет сразу полный заряд
     */
    public int getEnergy(ItemStack stack) {
        if (!stack.hasTag()) return this.maxEnergy;
        return stack.getTag().getInt("Energy");
    }

    /* Устанавливает кол-во энергии.
     *
     * Значение автоматически ограничивается
     * диапазоном от 0 до maxEnergy
     */
    public void setEnergy(ItemStack stack, int energy) {
        CompoundNBT nbt = stack.getOrCreateTag();
        nbt.putInt("Energy", Math.max(0, Math.min(energy, this.maxEnergy)));
    }

    /* Вызывается один раз в момент, когда заряд батареи
     * впервые достигает нуля, пока предмет лежит в воде
     * Переопределяется в подклассах для эффектов(хотя, тут разве что будет только порча воды)
     */
    protected void onFullyDischarged(ItemStack stack, ItemEntity entity) {}

    // Время полного разряда в воде, в секундах
    protected float getWaterDischargeSeconds() {
        return 15.0f;
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity.level.isClientSide()) return false;

        if (this.waterResistance <= 0) return false;

        if (!entity.isInWater()) return false;

        if ((entity.level.getGameTime() + entity.getId()) % 20 != 0) return false;

        int current = getEnergy(stack);
        if (current <= 0) return false;

        float fractionPerSecond = 1.0f / getWaterDischargeSeconds();
        int damage = Math.max(1, Math.round(this.maxEnergy * fractionPerSecond));
        int newEnergy = Math.max(0, current - damage);
        setEnergy(stack, newEnergy);

        entity.level.playSound(null,
                entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.LAVA_EXTINGUISH, SoundCategory.NEUTRAL, 0.6f, 1.0f);

        if (entity.level instanceof ServerWorld) {
            ServerWorld server = (ServerWorld) entity.level;
            server.sendParticles(ParticleTypes.CLOUD,
                    entity.getX(), entity.getY() + 0.3, entity.getZ(),
                    5, 0.15, 0.15, 0.15, 0.02);
        }

        if (current > 0 && newEnergy == 0) {
            onFullyDischarged(stack, entity);
        }

        return false;
    }

    // Полоска прочности как индикатор заряда
    @Override
    public boolean showDurabilityBar(ItemStack stack) {return true;}

    /*
     * Вычисляет заполнение полоски.
     * Майн ожидает: 0.0 = целый предмет. 1.0 = полностью сломан
     * Поэтому значение инвертируется
     */
    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return 1.0 - ((double) getEnergy(stack) / (double) this.maxEnergy);
    }

    /*
     * Меняет цвет полоски заряда
     * используется HSV-градиент
     * красный --> жёлтый --> зелёный
     */
    @Override
    public int getRGBDurabilityForDisplay(ItemStack stack) {
        float ratio = (float) getEnergy(stack) / (float) this.maxEnergy;
        return MathHelper.hsvToRgb(ratio / 3.0f, 1.0f, 1.0f);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable World world, List<ITextComponent> tooltip, ITooltipFlag flag) {
        int currentlyEnergy = getEnergy(stack);
        int percent = (int) (((double) currentlyEnergy / (double) this.maxEnergy) * 100);

        tooltip.add(new TranslationTextComponent("tooltip.frs.battery.energy")
                .append(new StringTextComponent(": " + currentlyEnergy + " / " + this.maxEnergy + "FE"))
                .withStyle(TextFormatting.GRAY));

        TextFormatting color = TextFormatting.GREEN;
        if (percent <= 20) color = TextFormatting.RED;
        else if (percent <= 50) color = TextFormatting.YELLOW;

        tooltip.add(new TranslationTextComponent("tooltip.frs.battery.charge")
                .append(new StringTextComponent(": " + percent + "%"))
                .withStyle(color));
        super.appendHoverText(stack, world, tooltip, flag);
    }

    /*
     * Варианты батареи в креативном инвентаре(показывает сразу оба варианта):
     *
     * - полностью заряженная
     * - полностью разряженная
     */
    @Override
    public void fillItemCategory(ItemGroup group, net.minecraft.util.NonNullList<ItemStack> items) {
        if (this.allowdedIn(group)) {
            // Пустая
            ItemStack emptyStack = new ItemStack(this);
            this.setEnergy(emptyStack, 0);
            items.add(emptyStack);

            // Полностью заряженная
            ItemStack fullStack = new ItemStack(this);
            this.setEnergy(fullStack, this.maxEnergy);
            items.add(fullStack);
        }
    }
}
