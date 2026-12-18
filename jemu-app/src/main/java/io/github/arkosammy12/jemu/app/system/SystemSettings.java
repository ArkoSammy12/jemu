package io.github.arkosammy12.jemu.app.system;

import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;

import java.nio.file.Path;

public interface SystemSettings {

    void onCoreSettingChangedEvent(CoreSettingChangedEvent coreSettingChangedEvent);

    static String stringifyPath(Path path) {
        return path == null ? null : path.toString();
    }

}