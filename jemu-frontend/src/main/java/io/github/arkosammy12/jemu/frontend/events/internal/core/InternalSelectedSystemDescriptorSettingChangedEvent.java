package io.github.arkosammy12.jemu.frontend.events.internal.core;

import io.github.arkosammy12.jemu.frontend.events.SettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.internal.ListenableEvent;
import io.github.arkosammy12.jemu.frontend.gui.system.SystemDescriptor;
import org.jetbrains.annotations.Nullable;

public record InternalSelectedSystemDescriptorSettingChangedEvent(@Nullable SystemDescriptor systemDescriptor) implements ListenableEvent, SettingChangedEvent {}