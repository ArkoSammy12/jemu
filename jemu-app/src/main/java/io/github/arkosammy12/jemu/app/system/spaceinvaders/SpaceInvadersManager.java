package io.github.arkosammy12.jemu.app.system.spaceinvaders;

import io.github.arkosammy12.jemu.app.Jemu;
import io.github.arkosammy12.jemu.app.system.SystemAdapter;
import io.github.arkosammy12.jemu.app.system.SystemManager;
import io.github.arkosammy12.jemu.app.system.SystemRegistry;
import io.github.arkosammy12.jemu.app.system.SystemSettings;
import io.github.arkosammy12.jemu.core.spaceinvaders.SpaceInvadersController;
import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import io.github.arkosammy12.jemu.frontend.util.KeyAction;
import io.github.arkosammy12.jemu.frontend.util.MenuBarSettingsMenu;
import io.github.arkosammy12.jemu.frontend.util.PanelSettingsMenu;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class SpaceInvadersManager extends SystemManager {

    public SpaceInvadersManager(Jemu jemu, SystemRegistry systemRegistry) {
        super(jemu, systemRegistry);

        this.keyActionMap.put(KeyAction.NUM_1, SpaceInvadersController.Actions.ONE_PLAYER);
        this.keyActionMap.put(KeyAction.NUM_2, SpaceInvadersController.Actions.TWO_PLAYERS);
        this.keyActionMap.put(KeyAction.C, SpaceInvadersController.Actions.INSERT_COIN);
        this.keyActionMap.put(KeyAction.T, SpaceInvadersController.Actions.TILT);


        this.keyActionMap.put(KeyAction.A, SpaceInvadersController.Actions.PLAYER_ONE_LEFT);
        this.keyActionMap.put(KeyAction.S, SpaceInvadersController.Actions.PLAYER_ONE_FIRE);
        this.keyActionMap.put(KeyAction.D, SpaceInvadersController.Actions.PLAYER_ONE_RIGHT);

        this.keyActionMap.put(KeyAction.J, SpaceInvadersController.Actions.PLAYER_TWO_LEFT);
        this.keyActionMap.put(KeyAction.K, SpaceInvadersController.Actions.PLAYER_TWO_FIRE);
        this.keyActionMap.put(KeyAction.L, SpaceInvadersController.Actions.PLAYER_TWO_RIGHT);
    }

    @Override
    public SystemAdapter createSystem(boolean detectedAutomatically) throws Exception {
        return new SpaceInvadersAdapter(this.jemu, this);
    }

    @Override
    public boolean manages(SystemAdapter systemAdapter) {
        return systemAdapter instanceof SpaceInvadersAdapter;
    }

    @Override
    public Optional<? extends SystemSettings> getSystemSettings() {
        return Optional.of(this.getEmulationSettings());
    }

    SpaceInvadersSettings getEmulationSettings() {
        return this.systemRegistry.getEmulationSettings().getSpaceInvadersSettings();
    }

    @Override
    protected Optional<? extends MenuBarSettingsMenu> createMenuBarSettingsMenu(EventPublisher eventPublisher) {
        return Optional.of(new SpaceInvadersMenuBarSettings(this, eventPublisher));
    }

    @Override
    protected Optional<? extends PanelSettingsMenu> createPanelSettingsMenu(EventPublisher eventPublisher) {
        return Optional.of(new SpaceInvadersPanelSettings(this, eventPublisher));
    }

    @Override
    public String getName() {
        return "Space Invaders";
    }

    @Override
    public String getId() {
        return "space-invaders";
    }

    @Override
    public Collection<String> getFileExtensions() {
        return List.of();
    }

    record ROMHPathSettingChangedEvent(@Nullable Path path) implements CoreSettingChangedEvent, Supplier<@Nullable Path> {

        @Override
        @Nullable
        public Path get() {
            return this.path();
        }

    }

    record ROMGPathSettingChangedEvent(@Nullable Path path) implements CoreSettingChangedEvent, Supplier<@Nullable Path> {

        @Override
        @Nullable
        public Path get() {
            return this.path();
        }

    }

    record ROMFPathSettingChangedEvent(@Nullable Path path) implements CoreSettingChangedEvent, Supplier<@Nullable Path> {

        @Override
        @Nullable
        public Path get() {
            return this.path();
        }

    }

    record ROMEPathSettingChangedEvent(@Nullable Path path) implements CoreSettingChangedEvent, Supplier<@Nullable Path> {

        @Override
        @Nullable
        public Path get() {
            return this.path();
        }

    }

    record ExtraShipsSettingChangedEvent(SpaceInvadersSettings.ExtraShips extraShips) implements CoreSettingChangedEvent, Supplier<SpaceInvadersSettings.ExtraShips> {

        @Override
        public SpaceInvadersSettings.ExtraShips get() {
            return this.extraShips();
        }

    }

    record DifficultySettingChangedEvent(SpaceInvadersSettings.Difficulty difficulty) implements CoreSettingChangedEvent, Supplier<SpaceInvadersSettings.Difficulty> {

        @Override
        public SpaceInvadersSettings.Difficulty get() {
            return this.difficulty();
        }

    }

    record HideCoinInfoSettingChangedEvent(boolean hideCoinInfo) implements CoreSettingChangedEvent, Supplier<Boolean> {

        @Override
        public Boolean get() {
            return this.hideCoinInfo();
        }

    }

    record SoundEffectsDirectoryPathSettingChangedEvent(@Nullable Path path) implements CoreSettingChangedEvent, Supplier<@Nullable Path> {

        @Override
        @Nullable
        public Path get() {
            return this.path();
        }

    }

}