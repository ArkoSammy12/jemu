package io.github.arkosammy12.jemu.core.spaceinvaders;

import io.github.arkosammy12.jemu.core.common.SystemHost;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

public interface SpaceInvadersHost extends SystemHost {

    Optional<Path> getROMHPath();

    Optional<Path> getROMGPath();

    Optional<Path> getROMFPath();

    Optional<Path> getROMEPath();

    int getExtraShips();

    boolean getDifficulty();

    boolean hideCoinInfo();

    Map<SpaceInvadersAudioGenerator.SoundEffect.Type, SpaceInvadersAudioGenerator.SoundEffect> getSoundEffects();

}