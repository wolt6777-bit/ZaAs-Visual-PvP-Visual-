package com.zaas.fasteq;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

/** Rodzaj przedmiotu we wzorze: id itemu i (dla mikstur) id mikstury. */
public record EqItem(String item, String potion) {
	public static EqItem of(ItemStack stack) {
		String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
		String potion = null;
		if (contents != null && contents.potion().isPresent()) {
			potion = BuiltInRegistries.POTION.getKey(contents.potion().get().value()).toString();
		}
		return new EqItem(item, potion);
	}

	public boolean matches(ItemStack stack) {
		return !stack.isEmpty() && equals(of(stack));
	}

	public ItemStack toStack() {
		ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item)));
		if (potion != null) {
			BuiltInRegistries.POTION.get(Identifier.parse(potion))
					.ifPresent(holder -> stack.set(DataComponents.POTION_CONTENTS, new PotionContents(holder)));
		}
		return stack;
	}
}
