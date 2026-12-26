package com.zombies.wave;

import com.zombies.api.GameContext;
import com.zombies.api.WaveService;
import com.zombies.model.Difficulty;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

/**
 * Entry-point implementation of WaveService for Dead End.
 */
public class WaveServiceImpl implements WaveService {

    private final GameContext context;
    private final RoundTableRegistry roundTableRegistry;
    private final DifficultyScaler difficultyScaler;
    private final WaveSpawner waveSpawner;

    public WaveServiceImpl(GameContext context) {
        this(context, new RoundTableRegistry(), new DifficultyScaler());
    }

    public WaveServiceImpl(
            GameContext context,
            RoundTableRegistry roundTableRegistry,
            DifficultyScaler difficultyScaler) {
        this.context = Objects.requireNonNull(context, "context");
        this.roundTableRegistry = Objects.requireNonNull(roundTableRegistry, "roundTableRegistry");
        this.difficultyScaler = Objects.requireNonNull(difficultyScaler, "difficultyScaler");
        this.waveSpawner = new WaveSpawner(context);
    }

    @Override
    public void onEnable(JavaPlugin plugin) {
        // WaveService is ticked synchronously by the core game loop.
    }

    @Override
    public void registerListeners(JavaPlugin plugin) {
        // WaveService has no direct Bukkit event listeners.
    }

    @Override
    public void onDisable() {
        reset();
    }

    @Override
    public void startRound(int round, Difficulty difficulty) {
        RoundDefinition normalRound = roundTableRegistry.getNormalRound(round);
        RoundDefinition scaledRound = difficultyScaler.scaleRound(normalRound, difficulty);
        waveSpawner.startRound(scaledRound, difficulty != null ? difficulty : Difficulty.NORMAL);
    }

    @Override
    public void tickWaves() {
        waveSpawner.tick();
    }

    @Override
    public boolean isRoundSpawningComplete() {
        return waveSpawner.isSpawningComplete();
    }

    @Override
    public int getTotalPlannedForRound() {
        return waveSpawner.getTotalPlanned();
    }

    @Override
    public int getRemainingToSpawn() {
        return waveSpawner.getRemainingToSpawn();
    }

    @Override
    public void reset() {
        waveSpawner.reset();
    }

    public RoundTableRegistry getRoundTableRegistry() {
        return roundTableRegistry;
    }

    public DifficultyScaler getDifficultyScaler() {
        return difficultyScaler;
    }

    public RoundDefinition getCurrentRoundDefinition() {
        return waveSpawner.getActiveRound();
    }

    public GameContext getContext() {
        return context;
    }
}
