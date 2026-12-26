package dev.ryanhcode.sable.neoforge.platform;

import dev.ryanhcode.sable.platform.SableLoaderPlatform;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;
import java.nio.file.Path;

public class SableLoaderPlatformImpl implements SableLoaderPlatform {

	@Override
	public String getModVersion(final String modId) {
		return FMLLoader.getCurrent().getLoadingModList().getModFileById(modId).versionString();
	}

	@Override
	public Path getGameDirectory() {
		return FMLPaths.GAMEDIR.get();
	}
}
