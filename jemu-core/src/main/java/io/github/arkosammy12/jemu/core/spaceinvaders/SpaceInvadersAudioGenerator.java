package io.github.arkosammy12.jemu.core.spaceinvaders;

import io.github.arkosammy12.jemu.core.common.AudioGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class SpaceInvadersAudioGenerator implements AudioGenerator {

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
    public Optional<? extends SampleFrame> getSampleFrame() {
        return Optional.empty();
    }

    @Override
    public SampleFrameResampler getSampleFrameResampler() {
        return (_, _, _) -> Optional.empty();
    }

}