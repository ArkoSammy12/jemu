package io.github.arkosammy12.jemu.core.spaceinvaders;

import io.github.arkosammy12.jemu.core.common.AudioGenerator;
import io.github.arkosammy12.jemu.core.drivers.AudioDriver;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class SpaceInvadersAudioGenerator implements AudioGenerator {

    private final SpaceInvadersEmulator emulator;
    private final SampleFrameResampler sampleFrameResampler;

    public SpaceInvadersAudioGenerator(SpaceInvadersEmulator emulator) {
        this.emulator = emulator;
        this.sampleFrameResampler = (_, outputSamplesPerFrame, inputSampleFrame) -> {
            if (inputSampleFrame instanceof SampleFrame(Collection<SampleFrame.Element> elements)) {
                double[] sampleFrame = new double[outputSamplesPerFrame];
                for (SampleFrame.Element element : elements) {
                    double[] sampleBuffer = element.sampleBuffer();
                    double step = sampleBuffer.length / (double) outputSamplesPerFrame;
                    double pos = 0.0;
                    for (int i = 0; i < sampleFrame.length; i++) {
                        int index = Math.min((int) Math.round(pos), sampleBuffer.length - 1);
                        double sample = sampleBuffer[index];
                        sampleFrame[i] += sample;
                        pos += step;
                    }
                }

                double numberOfElements = elements.size();
                byte[] out = new byte[outputSamplesPerFrame * 2];
                for (int i = 0; i < sampleFrame.length; i++) {
                    short sample = (short) ((sampleFrame[i] / numberOfElements) * Short.MAX_VALUE);
                    out[i * 2] = (byte) ((int) sample & 0xFF);
                    out[i * 2 + 1] = (byte) (((int) sample >>> 8) & 0xFF);
                }

                return Optional.of(out);
            } else {
                return Optional.empty();
            }
        };
    }

    @Override
    public boolean isStereo() {
        return false;
    }

    @Override
    @NotNull
    public SampleSize getBytesPerSample() {
        return SampleSize.BYTES_2;
    }

    @Override
    public Optional<? extends AudioGenerator.SampleFrame> getSampleFrame() {
        Optional<? extends AudioDriver> optionalAudioDriver = this.emulator.getHost().getAudioDriver();
        if (optionalAudioDriver.isEmpty()) {
            return Optional.empty();
        }

        Collection<SampleFrame.Element> sampleFrameElements = new ArrayList<>();
        for (Map.Entry<SoundEffect.Type, SoundEffect> entry : this.emulator.getHost().getSoundEffects().entrySet()) {
            SoundEffect soundEffect = entry.getValue();
            sampleFrameElements.add(new SampleFrame.Element(soundEffect.getSampleFrame()));
        }

        return Optional.of(new SampleFrame(sampleFrameElements));
    }

    @Override
    public SampleFrameResampler getSampleFrameResampler() {
        return this.sampleFrameResampler;
    }

    public void writeSound1(int value) {
        this.setSoundEffectPlaying(SoundEffect.Type.UFO_LOOP, (value & 1) != 0);
        this.setSoundEffectPlaying(SoundEffect.Type.PLAYER_SHOT, (value & (1 << 1)) != 0);
        this.setSoundEffectPlaying(SoundEffect.Type.PLAYER_DIE, (value & (1 << 2)) != 0);
        this.setSoundEffectPlaying(SoundEffect.Type.INVADER_DIE, (value & (1 << 3)) != 0);
    }

    public void writeSound2(int value) {
        this.setSoundEffectPlaying(SoundEffect.Type.INVADER_WALK_1, (value & 1) != 0);
        this.setSoundEffectPlaying(SoundEffect.Type.INVADER_WALK_2, (value & (1 << 1)) != 0);
        this.setSoundEffectPlaying(SoundEffect.Type.INVADER_WALK_3, (value & (1 << 2)) != 0);
        this.setSoundEffectPlaying(SoundEffect.Type.INVADER_WALK_4, (value & (1 << 3)) != 0);
        this.setSoundEffectPlaying(SoundEffect.Type.UFO_HIT, (value & (1 << 4)) != 0);
    }

    private void setSoundEffectPlaying(SoundEffect.Type type, boolean value) {
        SoundEffect soundEffect = this.emulator.getHost().getSoundEffects().get(type);
        if (soundEffect != null) {
            soundEffect.setPlaying(value);
        }
    }

    private record SampleFrame(Collection<Element> elements) implements AudioGenerator.SampleFrame {

        private record Element(double[] sampleBuffer) {}

    }

    public static class SoundEffect {

        private final double[] samples;
        private final int samplesPerFrame;
        private final boolean loop;

        private boolean toggle;
        private boolean playing;
        private int sampleIndex;

        public SoundEffect(int sampleRate, boolean loop, double[] samples) {
            if (sampleRate < 1) {
                throw new IllegalArgumentException("Sample rate '%d' cannot be less than 1!".formatted(sampleRate));
            }
            this.samples = Arrays.copyOf(samples, samples.length);
            this.samplesPerFrame = (int) Math.ceil(sampleRate / SpaceInvadersEmulator.VIDEO_FRAMERATE);
            this.loop = loop;
        }

        private void setPlaying(boolean value) {
            if (this.loop) {
                this.toggle = value;
                this.playing = this.toggle;
            } else {
                if (!this.toggle && value) {
                    this.playing = true;
                }
                this.toggle = value;
            }

            if (!this.playing) {
                this.sampleIndex = 0;
            }
        }

        private double[] getSampleFrame() {
            double[] sampleFrame = new double[this.samplesPerFrame];
            if (this.playing) {
                for (int i = 0; i < sampleFrame.length; i++) {
                    if (this.playing && this.sampleIndex < this.samples.length) {
                        sampleFrame[i] = this.samples[this.sampleIndex];
                        this.sampleIndex++;
                        if (this.sampleIndex >= this.samples.length) {
                            this.sampleIndex = 0;
                            this.playing = this.loop;
                        }
                    } else {
                        break;
                    }
                }
            }
            return sampleFrame;
        }

        public enum Type {
            UFO_LOOP,
            PLAYER_SHOT,
            PLAYER_DIE,
            INVADER_DIE,
            INVADER_WALK_1,
            INVADER_WALK_2,
            INVADER_WALK_3,
            INVADER_WALK_4,
            UFO_HIT

        }

    }

}