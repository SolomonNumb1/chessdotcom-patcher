package local.botpatcher;

import java.security.MessageDigest;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;

final class Compatibility {
    enum Status {
        NOT_INSTALLED,
        NEW_VERSION,
        CHECK_CONTENTS,
        DIFFERENT_SIGNER,
        READY
    }

    static final String PKG = "com.chess";
    static final long VERSION = 280171;
    static final String SIGNER = "625370a3b6affdefd7649f686008dac5898767d9ab695a07c590fd7f3eacfc39";
    final long version;
    final Status status;

    private Compatibility(long version, Status status) {
        this.version = version;
        this.status = status;
    }

    static boolean canCheckSpeech(long version) {
        return version >= 280140 && version <= Integer.MAX_VALUE;
    }

    static Status classify(long version, String signer) {
        if (version <= 0) return Status.NOT_INSTALLED;
        if (version != VERSION) {
            if (canCheckSpeech(version) && (OnDeviceBuilder.VENDOR.equals(signer)
                    || signer != null && signer.equals(OnDeviceBuilder.knownSigner())))
                return Status.CHECK_CONTENTS;
            return Status.NEW_VERSION;
        }
        return SIGNER.equals(signer) ? Status.READY : Status.DIFFERENT_SIGNER;
    }

    static Compatibility read(PackageManager pm) {
        try {
            PackageInfo app = pm.getPackageInfo(PKG, PackageManager.GET_SIGNING_CERTIFICATES);
            long version = app.getLongVersionCode();
            Signature[] certs =
                    app.signingInfo == null ? null : app.signingInfo.getApkContentsSigners();
            String digest = null;
            if (certs != null && certs.length == 1) {
                byte[] sha = MessageDigest.getInstance("SHA-256").digest(certs[0].toByteArray());
                StringBuilder hex = new StringBuilder(64);
                for (byte b : sha) {
                    int v = b & 255;
                    hex.append(Character.forDigit(v >>> 4, 16))
                            .append(Character.forDigit(v & 15, 16));
                }
                digest = hex.toString();
            }
            return new Compatibility(version, classify(version, digest));
        } catch (PackageManager.NameNotFoundException ex) {
            return new Compatibility(-1, Status.NOT_INSTALLED);
        } catch (Exception ex) {
            return new Compatibility(VERSION, Status.DIFFERENT_SIGNER);
        }
    }
}
