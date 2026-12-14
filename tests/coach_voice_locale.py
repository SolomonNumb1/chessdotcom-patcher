"""Run CoachTextTest against the bundled English/Russian bases, without a game XAPK."""
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile


ROOT = Path(__file__).resolve().parents[1]
COACH = ROOT / "coach-overlay"


def run(tmp):
    sdk = Path(os.getenv("ANDROID_SDK_ROOT") or os.environ["ANDROID_HOME"])
    platform = sdk / "platforms/android-36/android.jar"
    cp = os.pathsep.join(map(str, (tmp, platform, os.environ["JADX_JAR"])))
    java_home = os.getenv("JAVA_HOME")
    bin_dir = Path(java_home) / "bin" if java_home else Path()
    with zipfile.ZipFile(ROOT / "inputs/coach-custom-bases.zip") as bases:
        for name in ("en.bzp", "ru.bzp"):
            (tmp / name).write_bytes(bases.read(name))
    key = tmp / "coach-codec.bin"
    with zipfile.ZipFile(ROOT / "inputs/coach-card-preview.zip") as bundle:
        key.write_bytes(bundle.read("assets/local-coach/v1/coach-codec.bin"))
    # CoachAudio initializes a main-thread handler on class load. This test
    # only calls its text matcher; no Android playback is simulated here.
    (tmp / "Looper.java").write_text(
        "package android.os; public class Looper {public static Looper getMainLooper(){return null;}}",
        encoding="utf-8")
    (tmp / "Handler.java").write_text(
        "package android.os; public class Handler {public Handler(Looper l){} "
        "public boolean post(Runnable r){throw new AssertionError();}}", encoding="utf-8")
    src = COACH / "src/local/chesscoach"
    subprocess.run([bin_dir / "javac", "-proc:none", "-encoding", "UTF-8", "-d", tmp, "-cp", cp,
                    tmp / "Looper.java", tmp / "Handler.java", src / "CoachAudio.java",
                    src / "CoachText.java", COACH / "stubs/com/chess/coach/Coach.java",
                    COACH / "tests/support/org/json/JSONObject.java",
                    COACH / "tests/local/chesscoach/CoachTextTest.java"], check=True)
    subprocess.run([bin_dir / "java", "-ea", "-cp", cp, "local.chesscoach.CoachTextTest",
                    tmp, key], check=True)


if __name__ == "__main__":
    with tempfile.TemporaryDirectory(prefix="coach-locale-") as directory:
        run(Path(directory))
