package com.mineadd.entity;

import net.minecraft.network.chat.Component;

/** Menandai nama boss bar milik Mineadd, supaya client menggambarnya dengan bingkai sendiri dan bos lain tetap seperti biasa. */
public final class BossBars {
	private static final String MARK = "mineadd:boss";

	private BossBars() {}

	public static Component name(Component name) {
		return name.copy().withStyle(style -> style.withInsertion(MARK));
	}

	/** shape = nama gambar bar khusus di gui/sprites/boss, berbentuk bosnya. */
	public static Component name(Component name, String shape) {
		return name.copy().withStyle(style -> style.withInsertion(MARK + "/" + shape));
	}

	public static boolean isOurs(Component name) {
		String mark = name.getStyle().getInsertion();
		return mark != null && (mark.equals(MARK) || mark.startsWith(MARK + "/"));
	}

	/** null = bar biasa. */
	public static String shape(Component name) {
		String mark = name.getStyle().getInsertion();
		return mark != null && mark.startsWith(MARK + "/") ? mark.substring(MARK.length() + 1) : null;
	}
}
