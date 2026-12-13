package io.github.arkosammy12.jemu.core.nes.ines;

import io.github.arkosammy12.jemu.core.nes.NESEmulator;

public interface NESFileHeaderData {

    int getProgramROMSize();

    int getCharacterROMSize();

    int getProgramRAMSize();

    int getNonVolatileProgramRAMSize();

    int getCharacterRAMSize();

    int getNonVolatileCharacterRAMSize();

    int getMapperNumber();

    int getSubmapperNumber();

    boolean getNametableArrangement();

    boolean hasAlternativeNametableLayout();

    boolean hasBattery();

    NESEmulator.TVSystem getTVSystem();

}
