package io.github.arkosammy12.jemu.app.system.commodore64;

import io.github.arkosammy12.jemu.app.Jemu;
import io.github.arkosammy12.jemu.app.renderers.DefaultVideoRenderer;
import io.github.arkosammy12.jemu.app.renderers.VideoRenderer;
import io.github.arkosammy12.jemu.core.common.Emulator;
import io.github.arkosammy12.jemu.frontend.events.VideoSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.util.StatusBar;
import net.miginfocom.layout.CC;
import net.miginfocom.layout.LC;
import net.miginfocom.swing.MigLayout;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;

public class Commodore64VideoRenderer extends JPanel implements VideoRenderer {

    private final DefaultVideoRenderer defaultVideoRenderer;
    private final JLabel tapeCounterLabel;
    private final JPanel tapeIndicatorPanel;
    private int lastTapeCounterValue;
    private boolean lastMotorActive;

    public Commodore64VideoRenderer(Jemu jemu, Emulator emulator) {
        super(new MigLayout(new LC().insets("0").fill().gridGap("0", "0")));

        this.defaultVideoRenderer = new DefaultVideoRenderer(jemu, emulator);
        this.defaultVideoRenderer.setFocusable(false);
        StatusBar statusBar = new StatusBar();
        this.tapeCounterLabel = statusBar.createLabel(new CC().gap("5"));

        this.tapeIndicatorPanel = new JPanel();
        this.tapeIndicatorPanel.setBackground(Color.BLACK);
        this.tapeIndicatorPanel.setForeground(Color.BLACK);
        this.tapeIndicatorPanel.setSize(10, 10);
        this.tapeIndicatorPanel.setPreferredSize(this.tapeIndicatorPanel.getSize());
        this.tapeIndicatorPanel.setMinimumSize(this.tapeIndicatorPanel.getSize());
        this.tapeIndicatorPanel.setMaximumSize(this.tapeIndicatorPanel.getSize());
        statusBar.add(this.tapeIndicatorPanel, new CC().gap("0"));

        statusBar.add(new JLabel(), new CC().growX().pushX());

        this.add(this.defaultVideoRenderer, new CC().grow().push().wrap());
        this.add(statusBar, new CC().grow().pushX().dockSouth().height("28!"));
        this.tapeCounterLabel.setVisible(true);

        this.tapeCounterLabel.setText("Tape: %03d".formatted(0));
    }

    @Override
    public void outputFrame(int[] frameBuffer) {
        this.defaultVideoRenderer.outputFrame(frameBuffer);
    }

    @Override
    public int getSystemDisplayWidth() {
        return this.defaultVideoRenderer.getSystemDisplayWidth();
    }

    @Override
    public int getSystemDisplayHeight() {
        return this.defaultVideoRenderer.getSystemDisplayHeight();
    }

    @Override
    public double getSystemAspectRatio() {
        return this.defaultVideoRenderer.getSystemAspectRatio();
    }

    @Override
    @NotNull
    public Component getComponent() {
        return this;
    }

    @Override
    public void requestFrame() {
        this.defaultVideoRenderer.requestFrame();
    }

    @Override
    public void onVideoSettingChangedEvent(VideoSettingChangedEvent videoSettingChangedEvent) {
        this.defaultVideoRenderer.onVideoSettingChangedEvent(videoSettingChangedEvent);
    }

    public void setTapeCounter(int counter) {
        counter %= 1000;
        if (counter != this.lastTapeCounterValue) {
            this.lastTapeCounterValue = counter;
            SwingUtilities.invokeLater(() -> this.tapeCounterLabel.setText("Tape: %03d".formatted(this.lastTapeCounterValue)));
        }
    }

    public void setMotorActive(boolean motorActive) {
        if (motorActive != this.lastMotorActive) {
            this.lastMotorActive = motorActive;
            SwingUtilities.invokeLater(() -> {
                Color color = motorActive ? Color.GREEN : Color.BLACK;
                this.tapeIndicatorPanel.setBackground(color);
                this.tapeIndicatorPanel.setForeground(color);
            });
        }
    }

    @Override
    public void close() {
        this.defaultVideoRenderer.close();
    }

}