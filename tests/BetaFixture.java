package local.botpatcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Map;

/** Extracted patcher assets; BETADEX1-3 do not require a separate helper or receipt. */
final class BetaFixture {
    private BetaFixture() {}

    static Map<String, byte[]> load(String profile, File verifiedBase) throws Exception {
        File assets = new File(profile).getAbsoluteFile().getParentFile();
        boolean[] used = {false};
        Map<String, byte[]> result;
        try (InputStream input = new FileInputStream(profile)) {
            result = BetaProfile.replacements(input, verifiedBase, (stock, size, hash) -> {
                if (used[0] || !stock.equals(verifiedBase)) throw new AssertionError("wrong slot9 source");
                used[0] = true;
                File helper = new File(assets, "beta9-helpers.dex");
                if (!helper.isFile() || helper.length() < 112 || helper.length() > 2_000_000)
                    throw new AssertionError("missing or invalid " + helper);
                return BetaSlot9Recipe.rebuild(stock, Files.readAllBytes(helper.toPath()), size, hash);
            });
        }
        if (used[0]) {
            File receipt = new File(assets, BotPatchProfile.REGISTRY_RECEIPT);
            if (receipt.length() != 64 || !BotPatchProfile.betaRegistry(Files.readAllBytes(receipt.toPath()),
                    ApkRepacker.digest(result.get("classes9.dex"))).supportsCustomBots())
                throw new AssertionError("unverified dynamic registry");
        }
        return result;
    }
}
