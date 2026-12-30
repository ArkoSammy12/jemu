package io.github.arkosammy12.jemu.frontend.config.settings.internal;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.frontend.audio.SampleRate;
import io.github.arkosammy12.jemu.frontend.audio.SoundDevice;
import io.github.arkosammy12.jemu.frontend.config.settings.AudioSettings;
import io.github.arkosammy12.jemu.frontend.events.internal.audio.*;
import io.github.arkosammy12.jemu.frontend.events.ui.ResetSettingsEvent;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public class InternalAudioSettings implements AudioSettings {

    @SerializedName("volume")
    private volatile int volume = 50;

    @SerializedName("mute")
    private volatile boolean mute = false;

    @SerializedName("sample_rate")
    private volatile SampleRate sampleRate = SampleRate.HZ_44100;

    @SerializedName("latency_ms")
    private volatile int latencyMs = 50;

    @SerializedName("sound_device")
    private volatile SoundDevice soundDevice;

    public void setVolume(int volume) {
        this.volume = volume;
    }

    @Override
    public int getVolume() {
        return this.volume;
    }

    public void setMute(boolean mute) {
        this.mute = mute;
    }

    @Override
    public boolean getMute() {
        return this.mute;
    }

    public void setSampleRate(@NotNull SampleRate sampleRate) {
        this.sampleRate = sampleRate;
    }

    @Override
    public SampleRate getSampleRate() {
        return this.sampleRate;
    }

    public void setLatencyMs(int latencyMs) {
        this.latencyMs = latencyMs;
    }

    @Override
    public int getLatencyMs() {
        return this.latencyMs;
    }

    public void setSoundDevice(@Nullable SoundDevice soundDevice) {
        this.soundDevice = soundDevice;
    }

    @Override
    public Optional<SoundDevice> getSoundDevice() {
        return Optional.ofNullable(this.soundDevice);
    }

    public void resetSettings(ResetSettingsEvent resetSettingsEvent) {
        EventPublisher publisher = resetSettingsEvent.getEventPublisher();
        publisher.publishEvent(new InternalVolumeChangedEvent(50));
        publisher.publishEvent(new InternalMuteEvent(false));
        publisher.publishEvent(new InternalSampleRateChangedEvent(SampleRate.HZ_44100));
        publisher.publishEvent(new InternalAudioLatencyChangedEvent(50));
        publisher.publishEvent(new InternalSoundDeviceChangedEvent(null));
    }

}