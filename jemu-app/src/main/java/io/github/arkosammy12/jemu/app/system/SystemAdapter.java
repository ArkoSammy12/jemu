package io.github.arkosammy12.jemu.app.system;

import io.github.arkosammy12.jemu.app.Jemu;
import io.github.arkosammy12.jemu.app.renderers.*;
import io.github.arkosammy12.jemu.app.io.EmulatorInitializer;
import io.github.arkosammy12.jemu.app.util.ThrowableConsumer;
import io.github.arkosammy12.jemu.app.exceptions.SystemRedirectException;
import io.github.arkosammy12.jemu.core.common.Emulator;
import io.github.arkosammy12.jemu.core.common.SystemHost;
import io.github.arkosammy12.jemu.core.exceptions.EmulatorException;
import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.core.SpeedModeSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.util.KeyAction;
import io.github.arkosammy12.jemu.frontend.util.InputListener;
import org.jetbrains.annotations.Nullable;

import javax.sound.sampled.LineUnavailableException;
import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;

public abstract class SystemAdapter implements SystemHost, Closeable {

    protected final Jemu jemu;
    protected final SystemManager systemManager;

    private byte @Nullable [] rom;

    @Nullable
    private Path path;

    @Nullable
    private volatile Emulator emulator;

    @Nullable
    private volatile AudioRenderer audioRenderer;

    @Nullable
    private volatile VideoRenderer videoRenderer;

    public SystemAdapter(Jemu jemu, SystemManager systemManager) throws LineUnavailableException {
        this.jemu = jemu;
        this.systemManager = systemManager;
    }

    @Override
    public String getSystemName() {
        return this.systemManager.getName();
    }

    public Optional<Emulator> getEmulator() {
        return Optional.ofNullable(this.emulator);
    }

    @Override
    public Optional<byte[]> getROM() {
        return Optional.ofNullable(this.rom).map(rom -> Arrays.copyOf(rom, rom.length));
    }

    @Override
    public Optional<Path> getROMPath() {
        return Optional.ofNullable(this.path);
    }

    @Override
    public Optional<? extends VideoRenderer> getVideoDriver() {
        return Optional.ofNullable(this.videoRenderer);
    }

    @Override
    public Optional<? extends AudioRenderer> getAudioDriver() {
        return Optional.ofNullable(this.audioRenderer);
    }

    public void powerCycle(EmulatorInitializer emulatorInitializer) throws LineUnavailableException, SystemRedirectException, IOException {
        this.initialize(emulatorInitializer, false);
    }

    public void reset(EmulatorInitializer emulatorInitializer) throws LineUnavailableException, SystemRedirectException, IOException {
        this.initialize(emulatorInitializer, true);
    }

    public void onFrame() {
        this.getVideoDriver().ifPresent(VideoRenderer::requestFrame);
        this.getAudioDriver().ifPresent(AudioRenderer::onFrame);
    }

    public void onCoreSettingChangedEvent(CoreSettingChangedEvent coreSettingChangedEvent) throws LineUnavailableException {
        switch (coreSettingChangedEvent) {
            case SpeedModeSettingChangedEvent speedModeSettingChangedEvent -> ThrowableConsumer.ifPresentThrowing(this.getAudioDriver(), audioRenderer -> audioRenderer.setSpeedMode(speedModeSettingChangedEvent.getSpeedMode()));
            default -> {}
        }
    }

    protected abstract Emulator createEmulator();

    protected VideoRenderer createVideoRenderer(Emulator emulator) {
        return new DefaultVideoRenderer(this.jemu, emulator);
    }

    protected AudioRenderer createAudioRenderer(Emulator emulator) throws LineUnavailableException {
        return emulator.getAudioGenerator().isStereo() ? new StereoAudioRenderer(jemu, emulator) : new MonoAudioRenderer(jemu, emulator);
    }

    protected InputListener createInputListener() {
        return new InputListener() {

            @Override
            public void onKeyActionPressed(KeyAction keyAction) {
                systemManager.getActionsForKey(keyAction).ifPresent(actions -> getEmulator().map(Emulator::getSystemController).ifPresent(systemController -> actions.forEach(systemController::pressAction)));
            }

            @Override
            public void onKeyActionReleased(KeyAction keyAction) {
                systemManager.getActionsForKey(keyAction).ifPresent(actions -> getEmulator().map(Emulator::getSystemController).ifPresent(systemController -> actions.forEach(systemController::releaseAction)));
            }

        };
    }

    protected void initialize(EmulatorInitializer initializer, boolean tryReset) throws LineUnavailableException, IOException {
        this.rom = initializer.getROMImage().map(romImage -> Arrays.copyOf(romImage, romImage.length)).orElse(null);
        this.path = initializer.getROMPath().orElse(null);

        if (tryReset && this.emulator instanceof Emulator.Resetable resetableEmulator) {
            resetableEmulator.reset();
        } else {
            ThrowableConsumer.ifPresentThrowing(this.getEmulator(), Emulator::close);
            this.emulator = this.createEmulator();
        }

        ThrowableConsumer.ifPresentThrowing(this.getVideoDriver(), VideoRenderer::close);
        this.getAudioDriver().ifPresent(AudioRenderer::close);

        ThrowableConsumer.ifPresentThrowing(this.getEmulator(), emulator -> this.audioRenderer = this.createAudioRenderer(emulator));
        this.jemu.getMainWindow().getSystemViewport().setSystemDisplay(() -> {
            this.getEmulator().ifPresent(emulator -> this.videoRenderer = this.createVideoRenderer(emulator));
            return this.getVideoDriver();
        });
        this.jemu.getMainWindow().getSystemViewport().setInputListener(this.createInputListener());
    }

    @Override
    public void close() throws IOException {
        ThrowableConsumer.ifPresentThrowing(this.getVideoDriver(), VideoRenderer::close);
        this.getAudioDriver().ifPresent(AudioRenderer::close);
        ThrowableConsumer.ifPresentThrowing(this.getEmulator(), Emulator::close);
    }

    public static byte[] readRawROM(Path path) {
        try {
            return Files.readAllBytes(path);
        } catch (Exception e) {
            throw new EmulatorException("Failed to read ROM file from path: " + path, e);
        }
    }

}
