package io.github.arkosammy12.jemu.frontend.config.settings.internal;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.frontend.config.settings.WindowSettings;
import io.github.arkosammy12.jemu.frontend.events.internal.window.InternalAlwaysOnTopSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.internal.window.InternalStartInFullscreenSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.ui.ResetSettingsEvent;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;

public class InternalWindowSettings implements WindowSettings {

    @SerializedName("always_on_top")
    private volatile boolean alwaysOnTop = false;

    @SerializedName("start_in_fullscreen")
    private volatile boolean startInFullscreen = false;

    public void setAlwaysOnTop(boolean alwaysOnTop) {
        this.alwaysOnTop = alwaysOnTop;
    }

    @Override
    public boolean getAlwaysOnTop() {
        return this.alwaysOnTop;
    }

    public void setStartInFullscreen(boolean startInFullscreen) {
        this.startInFullscreen = startInFullscreen;
    }

    @Override
    public boolean getStartInFullscreen() {
        return this.startInFullscreen;
    }

    public void resetSettings(ResetSettingsEvent resetSettingsEvent) {
        EventPublisher publisher = resetSettingsEvent.getEventPublisher();
        publisher.publishEvent(new InternalAlwaysOnTopSettingChangedEvent(false));
        publisher.publishEvent(new InternalStartInFullscreenSettingChangedEvent(false));
    }

}