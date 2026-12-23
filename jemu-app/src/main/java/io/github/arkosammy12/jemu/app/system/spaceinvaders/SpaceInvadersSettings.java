package io.github.arkosammy12.jemu.app.system.spaceinvaders;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.app.system.SystemSettings;
import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;
import org.jetbrains.annotations.Nullable;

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

    @Override
    public void onCoreSettingChangedEvent(CoreSettingChangedEvent coreSettingChangedEvent) {
        switch (coreSettingChangedEvent) {
            case SpaceInvadersManager.ROMHPathSettingChangedEvent(Path path) -> this.romHPath = SystemSettings.stringifyPath(path);
            case SpaceInvadersManager.ROMGPathSettingChangedEvent(Path path) -> this.romGPath = SystemSettings.stringifyPath(path);
            case SpaceInvadersManager.ROMFPathSettingChangedEvent(Path path) -> this.romFPath = SystemSettings.stringifyPath(path);
            case SpaceInvadersManager.ROMEPathSettingChangedEvent(Path path) -> this.romEPath = SystemSettings.stringifyPath(path);
            default -> {}
        }
    }

}