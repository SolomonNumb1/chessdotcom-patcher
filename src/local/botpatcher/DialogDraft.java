package local.botpatcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import java.io.IOException;
import java.util.ArrayList;
import java.util.function.Supplier;

/** Only retains an open dialog. No writes to a saved profile or opening book. */
final class DialogDraft {
    private final Activity host;
    private String file;
    private Supplier<ArrayList<String>> snapshot;
    DialogDraft(Activity host) { this.host = host; }

    void watch(AlertDialog dialog, Supplier<ArrayList<String>> read) {
        snapshot = read;
        dialog.setOnDismissListener(ignored -> {
            if (snapshot == read && !host.isChangingConfigurations() && !host.isDestroyed()) {
                snapshot = null;
                EditorDraft.discard(host.getCacheDir(), file);
                file = null;
            }
        });
    }

    void save(Bundle state) {
        if (snapshot == null) return;
        ArrayList<String> data = snapshot.get();
        if (data == null) return;
        String old = file;
        if (EditorDraft.inline(data)) {
            state.putStringArrayList("dialogFields", data);
            file = null;
        } else {
            try {
                file = EditorDraft.write(host.getCacheDir(), data);
                state.putString("dialogCache", file);
            } catch (IOException ignored) {
                // Storage unavailable: never fall back to a potentially oversized transaction.
                return;
            }
        }
        EditorDraft.discard(host.getCacheDir(), old);
    }

    ArrayList<String> restore(Bundle state) {
        if (state == null) return null;
        file = state.getString("dialogCache");
        return file == null ? state.getStringArrayList("dialogFields")
                : EditorDraft.read(host.getCacheDir(), file);
    }
}
