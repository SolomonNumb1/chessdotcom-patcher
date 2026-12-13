package local.botpatcher;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.json.JSONObject;

public final class CoachTransferTest {
    interface Checked { void run() throws Exception; }
    static void refuses(Checked work,String expected)throws Exception {
        try {work.run();}catch(IOException yes){if(!yes.getMessage().contains(expected))throw yes;return;}
        throw new AssertionError("invalid input accepted: "+expected);
    }
    public static void main(String[] args)throws Exception {
        String start="botchat-player_starts-5", withToken="botchat-player_hint-1";
        CoachPhraseCatalog index=new CoachPhraseCatalog();
        index.exact.put(start,new CoachPhraseCatalog.Phrase(start,"Hi","Privet"));
        index.exact.put(withToken,new CoachPhraseCatalog.Phrase(withToken,"Try %color%","Hod %color%"));
        byte[] wav=Files.readAllBytes(Path.of(args[0])), png=Files.readAllBytes(Path.of(args[1]));
        String audio=ApkRepacker.digest(wav)+".wav", avatar=ApkRepacker.digest(png)+".png";
        JSONObject profile=new JSONObject("{\"id\":\"local-install-id\",\"name\":\"Portable coach\",\"lang\":\"es-ES\","
           +"\"avatarBlob\":\""+avatar+"\",\"greeting\":\"\","
           +"\"lines\":{\"ru-RU\":{\""+start+"\":\"Davai igrat\"},\"es-ES\":{\""+start+"\":\"Hola\"}},"
           +"\"voice\":{\"es-ES\":{\""+start+"\":\""+audio+"\"}}}");
        Set<String> media=new LinkedHashSet<>();
        JSONObject clean=CoachTransfer.validated(profile,index,media);
        if(clean.has("id")||!"es-ES".equals(clean.getString("lang"))||!media.equals(Set.of(audio,avatar)))
            throw new AssertionError("identity or media did not normalize");
        Map<String,byte[]> assets=new LinkedHashMap<>();
        assets.put(audio,wav);assets.put(avatar,png);
        byte[] manifest=("{\"format\":\"chesscoach\",\"schema\":1,\"profile\":"+clean+"}").getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream output=new ByteArrayOutputStream();
        CoachArchive.write(output,manifest,assets);
        CoachArchive.Contents received=CoachArchive.read(new ByteArrayInputStream(output.toByteArray()));
        if(!Arrays.equals(manifest,received.manifest)||!Arrays.equals(wav,received.media.get(audio))
                ||!Arrays.equals(png,received.media.get(avatar)))throw new AssertionError("archive round trip changed data");
        refuses(()->CoachArchive.read(new ByteArrayInputStream(raw(manifest,"media/../clip.wav",wav))),"path");
        byte[] tampered=wav.clone();tampered[tampered.length-1]^=1;
        refuses(()->CoachArchive.read(new ByteArrayInputStream(raw(manifest,"media/"+audio,tampered))),"checksum");
        refuses(()->CoachArchive.read(new ByteArrayInputStream(raw(manifest,"media/"+audio,new byte[CoachMedia.MAX_VOICE+1]))),"too large");
        JSONObject invalid=new JSONObject("{\"name\":\"Coach\",\"lines\":{\"en-US\":{\""+withToken+"\":\"Missing argument\"}}}");
        refuses(()->CoachTransfer.validated(invalid,index,new HashSet<>()),"formatting");
        JSONObject unknown=new JSONObject("{\"name\":\"Coach\",\"lines\":{\"en-US\":{\"missing-id\":\"Unknown\"}}}");
        refuses(()->CoachTransfer.validated(unknown,index,new HashSet<>()),"unknown");
        if(!CoachTransfer.filename("../bad\\path").endsWith(".chesscoach")||CoachTransfer.filename("../bad\\path").contains("/"))
            throw new AssertionError("unsafe filename");
        Files.write(Path.of(args[2]),output.toByteArray());
        System.out.println("Round trip: locale, two language overrides, original WAV, PNG and fresh identity contract. Rejected traversal, tampering, oversized audio and invalid/unknown lines.");
    }
    static byte[] raw(byte[] manifest,String name,byte[] media)throws Exception {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("manifest.json"));zip.write(manifest);zip.closeEntry();
            zip.putNextEntry(new ZipEntry(name));zip.write(media);zip.closeEntry();
        }
        return out.toByteArray();
    }
}
