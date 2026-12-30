package io.github.arkosammy12.jemu.frontend.events.ui;

import io.github.arkosammy12.jemu.frontend.events.Event;
import io.github.arkosammy12.jemu.frontend.events.internal.ListenableEvent;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;

public interface ResetSettingsEvent extends Event, ListenableEvent {

    EventPublisher getEventPublisher();

}