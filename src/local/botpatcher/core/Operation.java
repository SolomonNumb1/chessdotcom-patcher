package local.botpatcher.core;

import java.io.IOException;

/** One declarative change to an APK entry set. */
public interface Operation {
    String name();

    void apply(FileSet files) throws IOException;
}
