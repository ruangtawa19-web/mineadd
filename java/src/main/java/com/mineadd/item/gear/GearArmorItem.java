package com.mineadd.item.gear;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Zirah dengan model 3D dari java/models/zirah.py. Satu set lengkap memberi bonus, lihat {@link Gear#register}. */
public class GearArmorItem extends ArmorItem implements GeoItem {
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk");
	/** Pembuat penggambar, diisi client. Bertipe Object karena kelas penggambar tidak ada di server. */
	public static Function<GearArmorItem, Object> client = item -> null;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	public final String set;

	GearArmorItem(String set, Holder<ArmorMaterial> material, Type type, Properties properties) {
		super(material, type, properties);
		this.set = set;
	}

	/** Keempat bagian dari set yang sama sedang dipakai. */
	public static boolean wears(LivingEntity user, String set) {
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (slot.isArmor() && slot != EquipmentSlot.BODY && !(user.getItemBySlot(slot).getItem() instanceof GearArmorItem piece && piece.set.equals(set))) {
				return false;
			}
		}
		return true;
	}

	@Override
	@SuppressWarnings({"unchecked", "rawtypes"})
	public void createGeoRenderer(Consumer consumer) {
		consumer.accept(client.apply(this));
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "move", 6, state ->
				state.setAndContinue(state.getData(DataTickets.ENTITY) instanceof LivingEntity user && user.walkAnimation.speed() > 0.25f ? WALK : IDLE)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("item.mineadd." + set + "_set.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
	}
}
