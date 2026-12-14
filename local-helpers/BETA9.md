# 280179 local-only helper DEX

Run `python tests/beta9_helpers.py` with JAVA_HOME (JDK 21), ANDROID_SDK_ROOT
(API 36 and build-tools 36.0.0), and the pinned JADX_JAR. No original APK,
resource pack, network access or signing key is needed for this test.

The helper builder reads the 19 local classes from slots 12-15 other than the
old Registry. It applies only the five local port sections of
`tests/beta-slot9/edits.txt`, then renders the three Mittens classes. It merges
these 22 classes with the independently assembled FanCatalog and the Java
overlay Registry, sorted by descriptor. It rejects duplicate or non-local
definitions.

`beta9.sha256` pins SHA-256 per static class. These hashes were computed by
serializing each class alone via DexPool, using the staged 280179 slot
`eaf939eab7fddd59e410ac5e3ccbb7ceef235a49d3aa91804bf318cc74abb34b` as the
migration reference. FanCatalog and Registry are deliberately checked against
their current source builds instead of historical pins. The builder checks
the canonical class digests both before and after the merge. The initial
24-class helper was independently compared to all 24 staged local classes.
Re-run the full-slot comparison on authorized original inputs before changing
the migration baseline. Do not generate new pins from an unverified output.
