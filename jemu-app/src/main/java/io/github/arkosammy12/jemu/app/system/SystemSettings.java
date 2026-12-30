package io.github.arkosammy12.jemu.app.system;

import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.ui.ResetSettingsEvent;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

public interface SystemSettings {

    void resetSettings(ResetSettingsEvent resetSettingsEvent);

    void onCoreSettingChangedEvent(CoreSettingChangedEvent coreSettingChangedEvent);

    static String stringifyPath(@Nullable Path path) {
        return path == null ? null : path.toString();
    }

    static Optional<Path> stringToPath(@Nullable String path) {
        return Optional.ofNullable(path).map(Paths::get);
    }

}