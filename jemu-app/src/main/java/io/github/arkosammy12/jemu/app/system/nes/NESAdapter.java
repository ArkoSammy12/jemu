package io.github.arkosammy12.jemu.app.system.nes;

import io.github.arkosammy12.jemu.app.Jemu;
import io.github.arkosammy12.jemu.app.io.EmulatorInitializer;
import io.github.arkosammy12.jemu.app.system.SystemAdapter;
import io.github.arkosammy12.jemu.core.common.Emulator;
import io.github.arkosammy12.jemu.core.exceptions.EmulatorException;
import io.github.arkosammy12.jemu.core.nes.NESEmulator;
import io.github.arkosammy12.jemu.core.nes.NESHost;
import io.github.arkosammy12.jemu.core.nes.ines.ExtendedINESFile;
import io.github.arkosammy12.jemu.core.nes.ines.INESFile;
import io.github.arkosammy12.jemu.core.nes.ines.NES20File;
import io.github.arkosammy12.jemu.core.nes.ines.NESFileHeaderData;

import javax.sound.sampled.LineUnavailableException;
import java.nio.file.Path;
import java.util.Optional;

public class NESAdapter extends SystemAdapter implements NESHost {

    private final NESManager nesManager;
    private String romTitle;

    public NESAdapter(Jemu jemu, NESManager systemManager) throws LineUnavailableException {
        this.nesManager = systemManager;
        super(jemu, systemManager);
    }

    @Override
    protected Emulator createEmulator() {
        return new NESEmulator(this);
    }

    @Override
    public Optional<String> getProgramTitle() {
        return Optional.ofNullable(this.romTitle);
    }

    @Override
    public Optional<Path> getSaveDataDirectory() {
        return this.jemu.getSavesDirectory();
    }

    @Override
    protected void initialize(EmulatorInitializer initializer, boolean tryReset) throws LineUnavailableException {
        this.romTitle = initializer.getRomPath().map(path -> path.getFileName().toString()).orElse(null);
        super.initialize(initializer, tryReset);
    }

    @Override
    public INESFile getINESFile(byte[] file) {
        try {
            int maskedByte7 = (int) file[7] & 0x0C;
            boolean bytes12To15AreZero = true;
            for (int i = 12; i <= 15; i++) {
                if (((int) file[i] & 0xFF) != 0) {
                    bytes12To15AreZero = false;
                    break;
                }
            }

            boolean hasByeTrainer = (((int) file[6] & 0xFF) & (1 << 2)) != 0;
            int programRomSizeBytes = NES20File.parseNes20ProgramRomSizeBytes(file);
            int characterRomSizeBytes = NES20File.parseNes20CharacterRomSizeBytes(file);

            int finalIndex = 16;
            if (hasByeTrainer) {
                finalIndex += 512;
            }

            finalIndex += programRomSizeBytes;
            finalIndex += characterRomSizeBytes;

            INESFile iNESFile;
            if (maskedByte7 == 0x08 && finalIndex <= file.length) {
                iNESFile = new NES20File(file);
            } else if (maskedByte7 == 0x04) {
                iNESFile = new INESFile(file);
            } else if (maskedByte7 == 0x00 && bytes12To15AreZero) {
                iNESFile = new ExtendedINESFile(file);
            } else {
                iNESFile = new INESFile(file);
            }

            return switch (this.nesManager.getEmulationSettings().getUseDatabaseSetting()) {
                case NEVER -> iNESFile;
                case OVER_INES_HEADER -> switch (iNESFile) {
                    case NES20File _ -> iNESFile;
                    case ExtendedINESFile _ -> {
                        Optional<NESFileHeaderData> databaseData = this.getDatabaseData(iNESFile, file);
                        if (databaseData.isPresent()) {
                            yield new ExtendedINESFile(databaseData.get(), file);
                        } else {
                            yield iNESFile;
                        }
                    }
                    case INESFile _ -> {
                        Optional<NESFileHeaderData> databaseData = this.getDatabaseData(iNESFile, file);
                        if (databaseData.isPresent()) {
                            yield new INESFile(databaseData.get(), file);
                        } else {
                            yield iNESFile;
                        }
                    }
                };
                case ALWAYS -> {
                    Optional<NESFileHeaderData> databaseData = this.getDatabaseData(iNESFile, file);
                    if (databaseData.isEmpty()) {
                        yield iNESFile;
                    } else {
                        yield switch (iNESFile) {
                            case NES20File _ -> new NES20File(databaseData.get(), file);
                            case ExtendedINESFile _ -> new ExtendedINESFile(databaseData.get(), file);
                            case INESFile _ -> new INESFile(databaseData.get(), file);
                        };
                    }
                }
            };

        } catch (ArrayIndexOutOfBoundsException e) {
            throw new EmulatorException("Error initializing from iNES file!", e);
        }
    }

    public Optional<NESFileHeaderData> getDatabaseData(INESFile iNESFile, byte[] file) {
        return this.nesManager.findDatabaseEntryFromNesFile(file, iNESFile.getHeaderData().getProgramRomSize() + iNESFile.getHeaderData().getCharacterRomSize(), iNESFile.getTrainer().isPresent());
    }

}
