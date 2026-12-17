package io.github.arkosammy12.jemu.app.renderers;

import io.github.arkosammy12.jemu.app.Jemu;
import io.github.arkosammy12.jemu.core.common.AudioGenerator;
import io.github.arkosammy12.jemu.core.common.Emulator;
import io.github.arkosammy12.jemu.core.drivers.AudioDriver;
import io.github.arkosammy12.jemu.frontend.audio.AudioChannels;
import io.github.arkosammy12.jemu.frontend.config.settings.SpeedMode;
import io.github.arkosammy12.jemu.frontend.events.AudioSettingChangedEvent;

import javax.sound.sampled.LineUnavailableException;
import java.io.Closeable;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public abstract class AudioRenderer implements AudioDriver, Closeable {

    protected final Jemu jemu;
    protected final Emulator emulator;

    private final AudioGenerator.SampleFrame emptySampleFrame = new AudioGenerator.SampleFrame() {};
    private final BlockingQueue<AudioGenerator.SampleFrame> sampleFrameBuffer = new ArrayBlockingQueue<>(2);
    private volatile boolean syncToAudio = true;

    public AudioRenderer(Jemu jemu, Emulator emulator) throws LineUnavailableException {
        this.jemu = jemu;
        this.emulator = emulator;

        SpeedMode speedMode = jemu.getMainWindow().getConfigurations().getSettings().getSpeedSettings().getSpeedMode();
        this.jemu.getAudioEngine().setAudioChannels(this.emulator.getAudioGenerator().isStereo() ? AudioChannels.STEREO : AudioChannels.MONO);
        this.jemu.getAudioEngine().setSampleFrameCallback(() -> Optional.ofNullable(this.sampleFrameBuffer.poll()).flatMap(sampleFrame -> this.emulator.getAudioGenerator().getSampleFrameResampler().resample(this.getSampleRate(), this.getSamplesPerFrame(), sampleFrame)).map(this::ensureBitDepth));
        this.setSpeedMode(speedMode);
    }

    @Override
    public int getSampleRate() {
        return this.jemu.getAudioEngine().getSampleRate();
    }

    @Override
    public int getSamplesPerFrame() {
        return this.jemu.getAudioEngine().getSamplesPerFrame();
    }

    public void setSpeedMode(SpeedMode speedMode) throws LineUnavailableException {
        this.syncToAudio = speedMode != SpeedMode.UNLIMITED;
        this.jemu.getAudioEngine().setFramerate(speedMode.scaleFramerate(emulator.getFramerate()));
        this.clearAudioBuffer();
    }

    public void onAudioSettingChangedEvent(AudioSettingChangedEvent audioSettingChangedEvent) {

    }

    public void onFrame() {
        if (this.syncToAudio) {
            try {
                Optional<? extends AudioGenerator.SampleFrame> sampleFrame = this.emulator.getAudioGenerator().getSampleFrame();
                this.sampleFrameBuffer.put(sampleFrame.isPresent() ? sampleFrame.get() : this.emptySampleFrame);
            } catch (InterruptedException _) {}
        }
    }

    protected abstract byte[] ensureBitDepth(byte[] buf);

    private void clearAudioBuffer() {
        this.sampleFrameBuffer.clear();
    }

    @Override
    public void close() {
        this.clearAudioBuffer();
    }

}
