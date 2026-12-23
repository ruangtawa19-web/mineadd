package com.mineadd.entity;

import net.minecraft.network.chat.Component;

/** Menandai nama boss bar milik Mineadd, supaya client menggambarnya dengan bingkai sendiri dan bos lain tetap seperti biasa. */
public final class BossBars {
	private static final String MARK = "mineadd:boss";

	private BossBars() {}

	public static Component name(Component name) {
		return name.copy().withStyle(style -> style.withInsertion(MARK));
	}

	public static boolean isOurs(Component name) {
		return MARK.equals(name.getStyle().getInsertion());
	}
}
