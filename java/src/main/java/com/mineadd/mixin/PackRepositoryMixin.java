package com.mineadd.mixin;

import com.mineadd.studio.StudioContent;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Memasang paket Mineadd Studio sebagai resource pack dan data pack yang selalu aktif. */
@Mixin(PackRepository.class)
public class PackRepositoryMixin {
	@Shadow
	@Final
	@Mutable
	private Set<RepositorySource> sources;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void mineadd$addStudioPacks(RepositorySource[] original, CallbackInfo ci) {
		for (RepositorySource source : original) {
			if (source instanceof BuiltInPackSource) {
				PackType type = source instanceof ServerPacksSource ? PackType.SERVER_DATA : PackType.CLIENT_RESOURCES;
				sources = new LinkedHashSet<>(sources);
				sources.add(StudioContent.repositorySource(type));
				return;
			}
		}
	}
}
