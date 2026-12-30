package io.github.arkosammy12.jemu.app.system.spaceinvaders;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.app.system.SystemSettings;
import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.ui.ResetSettingsEvent;
import io.github.arkosammy12.jemu.frontend.util.DisplayNamerProvider;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public class SpaceInvadersSettings implements SystemSettings {

    @Nullable
    @SerializedName("romh_path")
    private String romHPath;

    @Nullable
    @SerializedName("romg_path")
    private String romGPath;

    @Nullable
    @SerializedName("romf_path")
    private String romFPath;

    @Nullable
    @SerializedName("rome_path")
    private String romEPath;

    @SerializedName("extra_ships")
    private ExtraShips extraShips = ExtraShips.ZERO;

    @SerializedName("difficulty")
    private Difficulty difficulty = Difficulty.HARD;

    @SerializedName("hide_coin_info")
    private boolean hideCoinInfo;

    @SerializedName("sound_effects_directory_path")
    private String soundEffectsDirectoryPath;

    public Optional<Path> getROMHPath() {
        return SystemSettings.stringToPath(this.romHPath);
    }

    public Optional<Path> getROMGPath() {
        return SystemSettings.stringToPath(this.romGPath);
    }

    public Optional<Path> getROMFPath() {
        return SystemSettings.stringToPath(this.romFPath);
    }

    public Optional<Path> getROMEPath() {
        return SystemSettings.stringToPath(this.romEPath);
    }

    public ExtraShips getExtraShips() {
        return this.extraShips;
    }

    public Difficulty getDifficulty() {
        return this.difficulty;
    }

    public boolean hideCoinInfo() {
        return this.hideCoinInfo;
    }

    public Optional<Path> getSoundEffectsDirectory() {
        return SystemSettings.stringToPath(this.soundEffectsDirectoryPath);
    }

    @Override
    public void resetSettings(ResetSettingsEvent resetSettingsEvent) {
        EventPublisher publisher = resetSettingsEvent.getEventPublisher();
        publisher.publishEvent(new SpaceInvadersManager.ROMHPathSettingChangedEvent(null));
        publisher.publishEvent(new SpaceInvadersManager.ROMGPathSettingChangedEvent(null));
        publisher.publishEvent(new SpaceInvadersManager.ROMFPathSettingChangedEvent(null));
        publisher.publishEvent(new SpaceInvadersManager.ROMEPathSettingChangedEvent(null));
        publisher.publishEvent(new SpaceInvadersManager.ExtraShipsSettingChangedEvent(ExtraShips.ZERO));
        publisher.publishEvent(new SpaceInvadersManager.DifficultySettingChangedEvent(Difficulty.HARD));
        publisher.publishEvent(new SpaceInvadersManager.HideCoinInfoSettingChangedEvent(false));
        publisher.publishEvent(new SpaceInvadersManager.SoundEffectsDirectoryPathSettingChangedEvent(null));
    }

    @Override
    public void onCoreSettingChangedEvent(CoreSettingChangedEvent coreSettingChangedEvent) {
        switch (coreSettingChangedEvent) {
            case SpaceInvadersManager.ROMHPathSettingChangedEvent(Path path) -> this.romHPath = SystemSettings.stringifyPath(path);
            case SpaceInvadersManager.ROMGPathSettingChangedEvent(Path path) -> this.romGPath = SystemSettings.stringifyPath(path);
            case SpaceInvadersManager.ROMFPathSettingChangedEvent(Path path) -> this.romFPath = SystemSettings.stringifyPath(path);
            case SpaceInvadersManager.ROMEPathSettingChangedEvent(Path path) -> this.romEPath = SystemSettings.stringifyPath(path);
            case SpaceInvadersManager.ExtraShipsSettingChangedEvent(ExtraShips ships) -> this.extraShips = ships;
            case SpaceInvadersManager.DifficultySettingChangedEvent(Difficulty difficulty) -> this.difficulty = difficulty;
            case SpaceInvadersManager.HideCoinInfoSettingChangedEvent(boolean hideCoinInfo) -> this.hideCoinInfo = hideCoinInfo;
            case SpaceInvadersManager.SoundEffectsDirectoryPathSettingChangedEvent(Path path) -> this.soundEffectsDirectoryPath = SystemSettings.stringifyPath(path);
            default -> {}
        }
    }

    public enum ExtraShips implements DisplayNamerProvider {
        @SerializedName("zero")
        ZERO("Zero", 0b00),

        @SerializedName("one")
        ONE("One", 0b01),

        @SerializedName("two")
        TWO("Two", 0b10),

        @SerializedName("three")
        THREE("Three", 0b11);

        private final String displayName;
        private final int intValue;

        ExtraShips(String displayName, int intValue) {
            this.displayName = displayName;
            this.intValue = intValue;
        }

        @Override
        public String getDisplayName() {
            return this.displayName;
        }

        public int getIntValue() {
            return this.intValue;
        }

    }

    public enum Difficulty implements DisplayNamerProvider {
        @SerializedName("easy")
        EASY("Easy"),

        @SerializedName("hard")
        HARD("Hard");

        private final String displayName;

        Difficulty(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String getDisplayName() {
            return this.displayName;
        }

    }

}