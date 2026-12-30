package io.github.arkosammy12.jemu.frontend.config.settings.internal;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.frontend.config.settings.SpeedMode;
import io.github.arkosammy12.jemu.frontend.config.settings.SpeedSettings;
import io.github.arkosammy12.jemu.frontend.events.internal.core.InternalSpeedModeSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.ui.ResetSettingsEvent;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import org.jetbrains.annotations.NotNull;

public class InternalSpeedSettings implements SpeedSettings {

    @SerializedName("speed_mode")
    private volatile SpeedMode speedMode = SpeedMode.NORMAL;

    public void setSpeedMode(@NotNull SpeedMode speedMode) {
        this.speedMode = speedMode;
    }

    @Override
    public SpeedMode getSpeedMode() {
        return this.speedMode;
    }

    public void resetSettings(ResetSettingsEvent resetSettingsEvent) {
        EventPublisher publisher = resetSettingsEvent.getEventPublisher();
        publisher.publishEvent(new InternalSpeedModeSettingChangedEvent(SpeedMode.NORMAL));
    }

}