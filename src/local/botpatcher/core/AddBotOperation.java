package local.botpatcher.core;

import java.io.IOException;
import java.util.Map;

/** {@code bot.add}: turns a {@link BotSpec} into plain game assets. */
public final class AddBotOperation implements Operation {
    private final AddBot addBot;
    private final BotSpec spec;

    public AddBotOperation(BotSpec spec, EventCatalog catalog, byte[] avatar) {
        this.spec = spec;
        this.addBot = new AddBot(spec, catalog, avatar);
    }

    @Override
    public String name() {
        return "bot.add:" + spec.slug;
    }

    @Override
    public void apply(FileSet files) throws IOException {
        Map<String, byte[]> generated = addBot.apply();
        for (String path : generated.keySet()) {
            if (files.has(path)) throw new IOException("asset exists: " + path);
        }
        for (Map.Entry<String, byte[]> entry : generated.entrySet())
            files.put(entry.getKey(), entry.getValue());
    }
}
