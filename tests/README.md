# Test suite

Run the fast, dependency-free checks with:

```bash
python tests/run_all.py
```

Run the complete local build with Java 21:

```bash
./gradlew clean build
```

The dedicated-server smoke test writes its own configuration and world under `build/smoke-server/`. Development servers use `run/1.21.1/`. The Gradle test task runs the Underground tests with Fabric Loader and JUnit. To run the server check locally after reviewing the Minecraft EULA, use the following command.

```bash
python tests/smoke_server.py --allow-local
```

The compass geometry check compiles the production Java helper with the local JDK and exercises direction and distance formatting.

The lobby rotation check compiles the production journal and catalog, then verifies cancellation, four-map cycling, failed-restart recovery, isolated world paths and persistence across JVM launches using temporary files.

The suite checks resource JSON, Fabric metadata, Java source invariants, mixin registration, option and command coverage, corrected gameplay algorithms, and pre-generation buffer lifecycle contracts. The Gradle and smoke commands cover compilation, packaging, and server startup. Multiplayer behavior that requires real client connections still needs the manual procedures under `docs/agent_run/`.
