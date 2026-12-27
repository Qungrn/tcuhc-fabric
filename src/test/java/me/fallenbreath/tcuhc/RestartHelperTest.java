package me.fallenbreath.tcuhc;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RestartHelperTest {
	@Test
	void ignoresScriptsInsideTheSaveAndDirectoriesNamedLikeScripts(@TempDir Path dir) throws IOException {
		Path world = Files.createDirectory(dir.resolve("world")).resolve(".");
		String name = UhcGameManager.restartHelperNames().getFirst();
		Files.createFile(world.resolve(name));
		Files.createDirectory(dir.resolve(name));
		assertThrows(UhcGameManager.MissingRestartHelperException.class,
				() -> UhcGameManager.findRestartHelper(world, dir));
	}

	@Test
	void prefersWorkingDirectoryThenTriesTheWorldParent(@TempDir Path dir) throws IOException {
		Path cwd = Files.createDirectory(dir.resolve("server home"));
		Path world = Files.createDirectory(dir.resolve("world")).resolve(".");
		String name = UhcGameManager.restartHelperNames().getLast();
		Path sibling = Files.createFile(dir.resolve(name));
		assertEquals(sibling, UhcGameManager.findRestartHelper(world, cwd));
		Path local = Files.createFile(cwd.resolve(name));
		assertEquals(local, UhcGameManager.findRestartHelper(world, cwd));
	}
}
