package local.botpatcher;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class EditorDraftTest {
    public static void main(String[] args) throws Exception {
        File cache = Files.createTempDirectory("editor-draft-test").toFile();
        File dir = new File(cache, "editor-drafts");
        List<String> shortText = Arrays.asList("1", "Привет ♞", "", "2", "");
        List<String> large = Arrays.asList("PGN", String.join("", Collections.nCopies(524288, "я")), "24");
        if (!EditorDraft.inline(shortText) || EditorDraft.inline(large)) throw new AssertionError();
        String id = EditorDraft.write(cache, large);
        if (!large.equals(EditorDraft.read(cache, id))) throw new AssertionError();
        if (EditorDraft.read(cache, "../" + id) != null) throw new AssertionError();
        Files.write(new File(dir, id).toPath(), new byte[]{0,0,0,1,127,-1,-1,-1});
        if (EditorDraft.read(cache, id) != null) throw new AssertionError();
        EditorDraft.discard(cache, id);
        if (EditorDraft.read(cache, id) != null) throw new AssertionError();
        for (int i = 0; i < 7; i++) {
            id = EditorDraft.write(cache, shortText);
            if (!shortText.equals(EditorDraft.read(cache, id))) throw new AssertionError();
        }
        File[] rest = Objects.requireNonNull(dir.listFiles());
        if (rest.length != 4) throw new AssertionError();
        for (File file : rest) EditorDraft.discard(cache, file.getName());
        Files.delete(dir.toPath());
        Files.delete(cache.toPath());
        System.out.println("EditorDraftTest passed");
    }
}
