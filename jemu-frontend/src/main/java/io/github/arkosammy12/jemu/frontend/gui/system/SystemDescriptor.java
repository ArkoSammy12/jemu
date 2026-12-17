package io.github.arkosammy12.jemu.frontend.gui.system;

import io.github.arkosammy12.jemu.frontend.util.EventPublisher;

import javax.swing.*;
import java.util.Collection;
import java.util.Optional;

public interface SystemDescriptor {

    String getName();

    String getId();

    Collection<String> getFileExtensions();

    default Optional<Category> getCategory() {
        return Optional.empty();
    }

    Optional<? extends JMenu> createMenuSettings(EventPublisher eventPublisher);

    Optional<? extends JPanel> createPanelSettings(EventPublisher eventPublisher);

    interface Category {

        String getName();

    }

}
