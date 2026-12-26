package io.github.arkosammy12.jemu.app.system.spaceinvaders;

import io.github.arkosammy12.jemu.app.Jemu;
import io.github.arkosammy12.jemu.app.system.SystemAdapter;
import io.github.arkosammy12.jemu.core.common.Emulator;
import io.github.arkosammy12.jemu.core.exceptions.EmulatorException;
import io.github.arkosammy12.jemu.core.spaceinvaders.SpaceInvadersAudioGenerator;
import io.github.arkosammy12.jemu.core.spaceinvaders.SpaceInvadersEmulator;
import io.github.arkosammy12.jemu.core.spaceinvaders.SpaceInvadersHost;
import org.tinylog.Logger;

import javax.sound.sampled.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class SpaceInvadersAdapter extends SystemAdapter implements SpaceInvadersHost {

    private final SpaceInvadersManager spaceInvadersManager;
    private final Map<SpaceInvadersAudioGenerator.SoundEffect.Type, SpaceInvadersAudioGenerator.SoundEffect> soundEffectMap;

    public SpaceInvadersAdapter(Jemu jemu, SpaceInvadersManager systemManager) throws LineUnavailableException {
        super(jemu, systemManager);
        this.spaceInvadersManager = systemManager;

        Optional<Path> optionalSoundEffectsDirectoryPath = this.spaceInvadersManager.getEmulationSettings().getSoundEffectsDirectory();
        if (optionalSoundEffectsDirectoryPath.isEmpty()) {
            Logger.warn("Sound effects directory path for system '%s' not provided!".formatted(this.getSystemName()));
            this.soundEffectMap = Map.of();
            return;
        }

        Path soundEffectsDirectoryPath = optionalSoundEffectsDirectoryPath.get();
        if (!Files.exists(soundEffectsDirectoryPath)) {
            throw new EmulatorException("The provided sound effects directory path '%s' for system '%s' does not exist!".formatted(soundEffectsDirectoryPath.toString(), this.getSystemName()));
        }

        if (!Files.isDirectory(soundEffectsDirectoryPath)) {
            throw new EmulatorException("The provided sound effects directory path '%s' for system '%s' is not a directory!".formatted(soundEffectsDirectoryPath.toString(), this.getSystemName()));
        }

        Map<SpaceInvadersAudioGenerator.SoundEffect.Type, SpaceInvadersAudioGenerator.SoundEffect> soundEffectMap = new HashMap<>();
        for (SpaceInvadersAudioGenerator.SoundEffect.Type type : SpaceInvadersAudioGenerator.SoundEffect.Type.values()) {

            int index = switch (type) {
                case UFO_LOOP -> 0;
                case PLAYER_SHOT -> 1;
                case PLAYER_DIE -> 2;
                case INVADER_DIE -> 3;
                case INVADER_WALK_1 -> 4;
                case INVADER_WALK_2 -> 5;
                case INVADER_WALK_3 -> 6;
                case INVADER_WALK_4 -> 7;
                case UFO_HIT -> 8;
            };

            String waveFileName = "%d.wav".formatted(index);

            Path waveFilePath = soundEffectsDirectoryPath.resolve(waveFileName);
            if (!Files.exists(waveFilePath)) {
                Logger.warn("Sound effect file '%s' for system '%s' not found!".formatted(waveFileName, this.getSystemName()));
                continue;
            }

            if (!Files.isRegularFile(waveFilePath)) {
                Logger.warn("Sound effect file '%s' for system '%s' found but is not a regular file!".formatted(waveFileName, this.getSystemName()));
                continue;
            }

            try (AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(waveFilePath.toFile())) {
                AudioFormat audioFormat = audioInputStream.getFormat();
                int sampleSizeInBits = audioFormat.getSampleSizeInBits();
                if (sampleSizeInBits != 8 && sampleSizeInBits != 16) {
                    throw new IllegalArgumentException("Cannot use sound effect file with a sample size different from 8 or 16 bits!");
                }

                int channels = audioFormat.getChannels();
                if (channels != 1) {
                    throw new IllegalArgumentException("Cannot use a non-mono sound effect file!");
                }

                AudioFormat.Encoding encoding = audioFormat.getEncoding();
                if (encoding != AudioFormat.Encoding.PCM_SIGNED && encoding != AudioFormat.Encoding.PCM_UNSIGNED) {
                    throw new IllegalArgumentException("Cannot use non-PCM encoded sound effect file!");
                }

                int sampleRate = (int) audioFormat.getSampleRate();
                if (sampleRate != audioFormat.getSampleRate()) {
                    throw new IllegalArgumentException("Cannot use a non-integer sample rate!");
                }

                int divisor = (1 << sampleSizeInBits) - 1;
                List<Double> samples = new ArrayList<>();

                int sample;
                while ((sample = audioInputStream.read()) >= 0) {
                    samples.add((double) sample / (double) divisor);
                }

                soundEffectMap.put(type, new SpaceInvadersAudioGenerator.SoundEffect(sampleRate, type == SpaceInvadersAudioGenerator.SoundEffect.Type.UFO_LOOP, samples.stream().mapToDouble(Double::doubleValue).toArray()));
            } catch (Exception e) {
                Logger.error(e, "Failed to read sound effect file '%s' for system '%s'!".formatted(waveFileName, this.getSystemName()));
            }

        }

        this.soundEffectMap = Map.copyOf(soundEffectMap);

    }

    @Override
    protected Emulator createEmulator() {
        return new SpaceInvadersEmulator(this);
    }

    @Override
    public Optional<String> getProgramTitle() {
        return Optional.empty();
    }

    @Override
    public Optional<Path> getROMHPath() {
        return this.spaceInvadersManager.getEmulationSettings().getROMHPath();
    }

    @Override
    public Optional<Path> getROMGPath() {
        return this.spaceInvadersManager.getEmulationSettings().getROMGPath();
    }

    @Override
    public Optional<Path> getROMFPath() {
        return this.spaceInvadersManager.getEmulationSettings().getROMFPath();
    }

    @Override
    public Optional<Path> getROMEPath() {
        return this.spaceInvadersManager.getEmulationSettings().getROMEPath();
    }

    @Override
    public int getExtraShips() {
        return this.spaceInvadersManager.getEmulationSettings().getExtraShips().getIntValue();
    }

    @Override
    public boolean getDifficulty() {
        return switch (this.spaceInvadersManager.getEmulationSettings().getDifficulty()) {
            case HARD -> false;
            case EASY -> true;
        };
    }

    @Override
    public boolean hideCoinInfo() {
        return this.spaceInvadersManager.getEmulationSettings().hideCoinInfo();
    }

    @Override
    public Map<SpaceInvadersAudioGenerator.SoundEffect.Type, SpaceInvadersAudioGenerator.SoundEffect> getSoundEffects() {
        return this.soundEffectMap;
    }

}