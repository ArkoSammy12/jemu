package io.github.arkosammy12.jemu.app.renderers;

import io.github.arkosammy12.jemu.core.drivers.VideoDriver;
import io.github.arkosammy12.jemu.frontend.events.VideoSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.gui.SystemDisplayComponent;

import java.io.Closeable;

public interface VideoRenderer extends VideoDriver, SystemDisplayComponent, Closeable {

    void requestFrame();

    void onVideoSettingChangedEvent(VideoSettingChangedEvent videoSettingChangedEvent);

}
