package me.fallenbreath.tcuhc;

import me.fallenbreath.tcuhc.pregen.PreGenBufferManager;
import me.fallenbreath.tcuhc.util.SpawnPlatform;
import me.fallenbreath.tcuhc.util.UhcWorldData;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.scoreboard.ServerScoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LobbyBorderTest {
	@Test
	void restartAndMatchEndClearTheFinalCircle(@TempDir Path save) throws IOException {
		SharedConstants.createGameVersion();
		Bootstrap.initialize();
		Files.createFile(save.resolve("preload"));
		UhcGameManager.tryUpdateSaveFolder(save);

		MinecraftServer server = mock(MinecraftServer.class);
		ServerWorld world = mock(ServerWorld.class);
		when(server.getWorlds()).thenReturn(List.of(world));
		when(server.getWorld(World.OVERWORLD)).thenReturn(world);
		when(server.getPlayerManager()).thenReturn(mock(PlayerManager.class));
		when(world.getScoreboard()).thenReturn(mock(ServerScoreboard.class));
		GameRules rules = new GameRules();
		when(world.getGameRules()).thenReturn(rules);
		WorldBorder border = new WorldBorder();
		when(world.getWorldBorder()).thenReturn(border);

		try (var data = mockStatic(UhcWorldData.class);
			 var buffers = mockConstruction(PreGenBufferManager.class);
			 var platform = mockStatic(SpawnPlatform.class)) {
			data.when(UhcWorldData::load).thenReturn(mock(UhcWorldData.class));
			UhcGameManager game = new UhcGameManager(server);

			// An interrupted match left every Valley spawn outside the saved border.
			border.setCenter(6, 61);
			border.setSize(50);
			assertFalse(border.contains(-3.5, -7.5));
			rules.get(GameRules.DO_IMMEDIATE_RESPAWN).set(true, server);
			game.onServerInited();
			assertOpenBorder(border);
			assertFalse(rules.getBoolean(GameRules.DO_IMMEDIATE_RESPAWN));

			border.setCenter(-37, 82);
			border.interpolateSize(300, 50, 60_000);
			game.endGame();
			assertOpenBorder(border);
			game.returnToLobby();
			assertOpenBorder(border);
			platform.verify(() -> SpawnPlatform.generatePlatform(game, world), times(2));
		} finally {
			UhcGameManager.instance = null;
		}
	}

	private static void assertOpenBorder(WorldBorder border) {
		assertEquals(0, border.getCenterX());
		assertEquals(0, border.getCenterZ());
		assertEquals(WorldBorder.STATIC_AREA_SIZE, border.getSize());
		assertEquals(0, border.getSizeLerpTime());
		assertTrue(border.contains(-3.5, -7.5));
	}
}
