package io.github.arkosammy12.jemu.core.common;

import java.io.Closeable;

public interface Emulator extends Closeable {

    SystemHost getHost();

    VideoGenerator getVideoGenerator();

    AudioGenerator getAudioGenerator();

    SystemController getSystemController();

    void executeFrame();

    void executeCycle();

    double getFramerate();

    interface Resetable {

        void reset();

    }

}
