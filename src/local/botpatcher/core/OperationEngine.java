package local.botpatcher.core;

import java.io.IOException;
import java.util.List;

/**
 * Applies module operations to a copy of the entry set.
 *
 * <p>Atomic by construction: if anything fails, the caller keeps the original
 * files and no partial patch can be installed.
 */
public final class OperationEngine {
    private OperationEngine() {}

    public static FileSet apply(FileSet input, List<? extends Operation> operations)
            throws IOException {
        FileSet work = input.copy();
        for (Operation operation : operations) {
            try {
                operation.apply(work);
            } catch (IOException e) {
                throw new IOException("operation " + operation.name() + ": " + e.getMessage(), e);
            } catch (RuntimeException e) {
                throw new IOException("operation " + operation.name(), e);
            }
        }
        return work;
    }
}
