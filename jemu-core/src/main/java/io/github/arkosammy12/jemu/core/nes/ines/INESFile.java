package io.github.arkosammy12.jemu.core.nes.ines;

import io.github.arkosammy12.jemu.core.exceptions.EmulatorException;
import io.github.arkosammy12.jemu.core.nes.NESCartridge;
import io.github.arkosammy12.jemu.core.nes.NESEmulator;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Optional;

import static io.github.arkosammy12.jemu.core.util.ByteSizes.KB_16;
import static io.github.arkosammy12.jemu.core.util.ByteSizes.KB_8;

public sealed class INESFile permits ExtendedINESFile {

    private final byte[] programRomData;
    private final byte @Nullable [] characterRomData;
    private final byte @Nullable [] byteTrainer;

    private final NESFileHeaderData nesFileHeaderData;

    public INESFile(byte[] file) {
        this(null, file);
    }

    public INESFile(NESFileHeaderData nesFileHeaderData, byte[] file) {
        int flags6 = (int) file[6] & 0xFF;
        boolean hasByeTrainer = (flags6 & (1 << 2)) != 0;

        int programRomDataBeginIndex = 16;
        if (hasByeTrainer) {
            programRomDataBeginIndex += 512;
        }

        int programRomSizeBytes = this.getProgramRomSizeBytes(file);
        if (programRomSizeBytes <= 0) {
            throw new EmulatorException("PRG-ROM size header cannot be 0!");
        }

        this.programRomData = new byte[programRomSizeBytes];
        System.arraycopy(file, programRomDataBeginIndex, this.programRomData, 0, this.programRomData.length);

        if (hasByeTrainer) {
            this.byteTrainer = new byte[512];
            System.arraycopy(file, 16, this.byteTrainer, 0, this.byteTrainer.length);
        } else {
            this.byteTrainer = null;
        }

        int characterRomSizeBytes = this.getCharacterRomSizeBytes(file);
        if (characterRomSizeBytes <= 0) {
            this.characterRomData = null;
        } else {
            int characterRomDataBeginIndex = programRomDataBeginIndex + this.programRomData.length;
            this.characterRomData = new byte[characterRomSizeBytes];
            System.arraycopy(file, characterRomDataBeginIndex, this.characterRomData, 0, this.characterRomData.length);
        }

        this.nesFileHeaderData = nesFileHeaderData != null ? nesFileHeaderData : this.getINESFileHeaderData(file);
    }

    protected INESFile(INESFile iNESFile, NESFileHeaderData nesFileHeaderData) {
        this.programRomData = Arrays.copyOf(iNESFile.programRomData, iNESFile.programRomData.length);
        this.characterRomData = iNESFile.characterRomData == null ? null : Arrays.copyOf(iNESFile.characterRomData, iNESFile.characterRomData.length);
        this.byteTrainer = iNESFile.byteTrainer == null ? null : Arrays.copyOf(iNESFile.byteTrainer, iNESFile.byteTrainer.length);
        this.nesFileHeaderData = nesFileHeaderData;
    }

    public INESFile withHeaderData(NESFileHeaderData nesFileHeaderData) {
        return new INESFile(this, nesFileHeaderData);
    }

    private NESFileHeaderData getINESFileHeaderData(byte[] file) {
        int flags6 = (int) file[6] & 0xFF;
        int mapperNumber = this.getMapperNumber(file);
        int submapperNumber = this.getSubmapperNumber(file);
        int programRamSizeBytes = this.getProgramRamSize(file);
        int characterRamSizeBytes = this.getCharacterRamSize(file);
        int nonVolatileProgramRamSize = this.getNonVolatileProgramRamSize(file);
        int nonVolatileCharacterRamSize = this.getNonVolatileCharacterRamSize(file);
        NESEmulator.TVSystem tvSystem = this.getTVSystem(file);
        boolean nametableArrangement = (flags6 & 1) != 0;
        boolean hasBattery = (flags6 & (1 << 1)) != 0;
        boolean hasAlternativeNametableLayout = (flags6 & (1 << 3)) != 0;

        return new NESFileHeaderData() {
            @Override
            public int getProgramRomSize() {
                return programRomData.length;
            }

            @Override
            public int getCharacterRomSize() {
                return characterRomData == null ? 0 : characterRomData.length;
            }

            @Override
            public int getProgramRamSize() {
                return programRamSizeBytes;
            }

            @Override
            public int getNonVolatileProgramRamSize() {
                return nonVolatileProgramRamSize;
            }

            @Override
            public int getCharacterRamSize() {
                return characterRamSizeBytes;
            }

            @Override
            public int getNonVolatileCharacterRamSize() {
                return nonVolatileCharacterRamSize;
            }

            @Override
            public int getMapperNumber() {
                return mapperNumber;
            }

            @Override
            public int getSubmapperNumber() {
                return submapperNumber;
            }

            @Override
            public boolean getNametableArrangement() {
                return nametableArrangement;
            }

            @Override
            public boolean hasAlternativeNametableLayout() {
                return hasAlternativeNametableLayout;
            }

            @Override
            public boolean hasBattery() {
                return hasBattery;
            }

            @Override
            public NESEmulator.TVSystem getTVSystem() {
                return tvSystem;
            }
        };
    }

    protected int getProgramRomSizeBytes(byte[] file) {
        return ((int) file[4] & 0xFF) * KB_16;
    }

    protected int getCharacterRomSizeBytes(byte[] file) {
        return ((int) file[5] & 0xFF) * KB_8;
    }

    protected int getMapperNumber(byte[] file) {
        return ((int) file[6] >>> 4) & 0xF;
    }

    protected int getSubmapperNumber(byte[] file) {
        return 0;
    }

    protected int getProgramRamSize(byte[] file) {
        return KB_8;
    }

    protected int getCharacterRamSize(byte[] file) {
        return ((int) file[5] & 0xFF) == 0 ? KB_8 : 0;
    }

    protected int getNonVolatileProgramRamSize(byte[] file) {
        return 0;
    }

    protected int getNonVolatileCharacterRamSize(byte[] file) {
        return 0;
    }

    protected NESEmulator.TVSystem getTVSystem(byte[] file) {
        return NESEmulator.TVSystem.NTSC;
    }

    public byte[] getProgramRom() {
        return Arrays.copyOf(this.programRomData, this.programRomData.length);
    }

    public Optional<byte[]> getCharacterRom() {
        return Optional.ofNullable(this.characterRomData == null ? null : Arrays.copyOf(this.characterRomData, this.characterRomData.length));
    }

    public Optional<byte[]> getTrainer() {
        return Optional.ofNullable(this.byteTrainer == null ? null : Arrays.copyOf(this.byteTrainer, this.byteTrainer.length));
    }

    public NESFileHeaderData getHeaderData() {
        return this.nesFileHeaderData;
    }

    public int getTotalProgramRamSize() {
        return this.getHeaderData().getProgramRamSize() + this.getHeaderData().getNonVolatileProgramRamSize();
    }

    public int getTotalCharacterRamSize() {
        return this.getHeaderData().getCharacterRamSize() + this.getHeaderData().getNonVolatileCharacterRamSize();
    }

}
