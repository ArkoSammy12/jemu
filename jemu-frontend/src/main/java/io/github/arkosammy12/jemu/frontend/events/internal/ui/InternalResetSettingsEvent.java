package io.github.arkosammy12.jemu.frontend.events.internal.ui;

import io.github.arkosammy12.jemu.frontend.events.internal.InternalEvent;
import io.github.arkosammy12.jemu.frontend.events.internal.ListenableEvent;
import io.github.arkosammy12.jemu.frontend.events.ui.ResetSettingsEvent;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;

public record InternalResetSettingsEvent(EventPublisher eventPublisher, Runnable onAcknowledge) implements InternalEvent, ResetSettingsEvent, ListenableEvent {

    @Override
    public EventPublisher getEventPublisher() {
        return this.eventPublisher();
    }

    @Override
    public void acknowledge() {
        onAcknowledge().run();
    }

}