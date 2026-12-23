package io.github.arkosammy12.jemu.app.system.spaceinvaders;

import io.github.arkosammy12.jemu.app.Jemu;
import io.github.arkosammy12.jemu.app.system.SystemAdapter;
import io.github.arkosammy12.jemu.core.common.Emulator;
import io.github.arkosammy12.jemu.core.spaceinvaders.SpaceInvadersEmulator;
import io.github.arkosammy12.jemu.core.spaceinvaders.SpaceInvadersHost;

import javax.sound.sampled.LineUnavailableException;
import java.nio.file.Path;
import java.util.Optional;

public class SpaceInvadersAdapter extends SystemAdapter implements SpaceInvadersHost {

    private final SpaceInvadersManager spaceInvadersManager;

    public SpaceInvadersAdapter(Jemu jemu, SpaceInvadersManager systemManager) throws LineUnavailableException {
        super(jemu, systemManager);
        this.spaceInvadersManager = systemManager;
    }

    @Override
    protected Emulator createEmulator() {
        return new SpaceInvadersEmulator(this);
    }

    @Override
    public Optional<String> getProgramTitle() {
        return Optional.empty();
    }

    @Override
    public Optional<Path> getROMHPath() {
        return this.spaceInvadersManager.getEmulationSettings().getROMHPath();
    }

    @Override
    public Optional<Path> getROMGPath() {
        return this.spaceInvadersManager.getEmulationSettings().getROMGPath();
    }

    @Override
    public Optional<Path> getROMFPath() {
        return this.spaceInvadersManager.getEmulationSettings().getROMFPath();
    }

    @Override
    public Optional<Path> getROMEPath() {
        return this.spaceInvadersManager.getEmulationSettings().getROMEPath();
    }

    @Override
    public int getExtraShips() {
        return this.spaceInvadersManager.getEmulationSettings().getExtraShips().getIntValue();
    }

    @Override
    public boolean getDifficulty() {
        return switch (this.spaceInvadersManager.getEmulationSettings().getDifficulty()) {
            case HARD -> false;
            case EASY -> true;
        };
    }

    @Override
    public boolean hideCoinInfo() {
        return this.spaceInvadersManager.getEmulationSettings().hideCoinInfo();
    }

}