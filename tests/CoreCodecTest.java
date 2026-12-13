package local.botpatcher.core;

import java.nio.charset.StandardCharsets;

public final class CoreCodecTest {
    public static void main(String[] args) throws Exception {
        String known =
                "GGpAVBYyC1l7HVICZ2gYalFLBzQAUFBdUB0oIhY8VlYsNAlBUAVBFzZwWWrju6LXuIn0wuPHlNBBNU4=";
        String json = "{\"speech_map\":{\"botchat-computer_captures\":\"Привет\"}}";
        eq(json, Bzp.decode(known.getBytes(StandardCharsets.US_ASCII)), "known vector");
        eq(known, new String(Bzp.encode(json), StandardCharsets.US_ASCII), "encode vector");
        eq("{}", Bzp.decode(Bzp.encode("{}")), "empty");

        Dialogue dialogue = new Dialogue();
        dialogue.setLine("computer", "captures", 2, "Привет");
        dialogue.setTrigger("captures", 8, null);
        eq(
                "{\"bot_actions\":{},\"speech_map\":{\"botchat-computer_captures-2\":\"Привет\"},"
                        + "\"triggers_metadata\":{\"captures\":{\"plyLimit\":8}}}",
                dialogue.json(),
                "dialogue json");

        Dialogue escaped = new Dialogue();
        escaped.put("botchat-player_starts", "a\"b\\c\n");
        eq(
                "{\"bot_actions\":{},\"speech_map\":{\"botchat-player_starts\":\"a\\\"b\\\\c\\n\"},"
                        + "\"triggers_metadata\":{}}",
                escaped.json(),
                "escaped json");
        StringBuilder control = new StringBuilder();
        Json.string(control, "x\u0001y");
        eq("\"x\\u0001y\"", control.toString(), "control escape");

        Dialogue actions = new Dialogue();
        actions.setLine("computer", "opening_nf3", 0, "go");
        actions.setAction("botchat-computer_opening_nf3", "set_speech_mode", "goose");
        check(
                actions
                        .json()
                        .contains(
                                "\"botchat-computer_opening_nf3\":[{\"actionName\":\"set_speech_mode\","
                                        + "\"argument\":\"goose\"}]"),
                "actions json");

        try {
            Bzp.decode("not base64!!".getBytes(StandardCharsets.US_ASCII));
            throw new AssertionError("invalid base64 accepted");
        } catch (java.io.IOException expected) {
            // ok
        }
        System.out.println("CoreCodecTest OK");
    }

    private static void eq(String expected, String actual, String label) {
        if (!expected.equals(actual)) throw new AssertionError(label + "\n" + expected + "\n" + actual);
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
