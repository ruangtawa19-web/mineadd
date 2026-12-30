package com.mineadd.client.vista;

import com.mineadd.Mineadd;
import java.lang.reflect.Method;

/** Bertanya ke Iris lewat API resminya tanpa menjadikannya syarat. */
final class IrisCheck {
	private static Object api;
	private static Method inUse;

	static {
		try {
			Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			api = type.getMethod("getInstance").invoke(null);
			inUse = type.getMethod("isShaderPackInUse");
		} catch (ReflectiveOperationException e) {
			Mineadd.LOG.warn("API Iris tidak dikenali; cakrawala tetap digambar", e);
		}
	}

	private IrisCheck() {}

	static boolean isOn() {
		try {
			return inUse != null && (boolean) inUse.invoke(api);
		} catch (ReflectiveOperationException e) {
			return false;
		}
	}
}
