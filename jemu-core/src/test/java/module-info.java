module jemu.core.test {
    requires org.tinylog.api;
    requires com.google.gson;
    requires org.junit.jupiter.api;
    requires jemu.core;
    requires it.unimi.dsi.fastutil;

    exports io.github.arkosammy12.jemu.core.test.util;

    exports io.github.arkosammy12.jemu.core.test.hardware;
    exports io.github.arkosammy12.jemu.core.test.hardware.sm83;
    exports io.github.arkosammy12.jemu.core.test.hardware.mos6502;
    exports io.github.arkosammy12.jemu.core.test.hardware.cdp1802;
    exports io.github.arkosammy12.jemu.core.test.hardware.intel8080;
    exports io.github.arkosammy12.jemu.core.test.gameboy;
    exports io.github.arkosammy12.jemu.core.test.nes;

    opens io.github.arkosammy12.jemu.core.test.hardware.sm83 to com.google.gson;
    opens io.github.arkosammy12.jemu.core.test.hardware.mos6502 to com.google.gson;
    opens io.github.arkosammy12.jemu.core.test.hardware.cdp1802 to com.google.gson;
    opens io.github.arkosammy12.jemu.core.test.hardware.intel8080 to com.google.gson;

}