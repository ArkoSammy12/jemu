package io.github.arkosammy12.jemu.frontend.events.internal.file;

import io.github.arkosammy12.jemu.frontend.events.SettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.internal.ListenableEvent;

public record InternalResetOnROMFileSelectSettingEvent(boolean value) implements ListenableEvent, SettingChangedEvent {}