package io.github.arkosammy12.jemu.frontend.events.internal.window;

import io.github.arkosammy12.jemu.frontend.events.SettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.internal.ListenableEvent;

public record InternalStartInFullscreenSettingChangedEvent(boolean value) implements ListenableEvent, SettingChangedEvent {}