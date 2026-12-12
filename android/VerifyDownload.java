import com.android.apksig.ApkVerifier;
import com.android.apksig.apk.ApkUtils;
import java.io.File;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.zip.ZipFile;

/** Offline cross-check for a downloaded V0.1 Debug APK, using Google's apksig library. */
public final class VerifyDownload {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected one APK path");
        File apk = new File(args[0]);
        try (ZipFile archive = new ZipFile(apk)) {
            ByteBuffer manifest = ByteBuffer.wrap(archive.getInputStream(
                archive.getEntry("AndroidManifest.xml")).readAllBytes());
            String id = ApkUtils.getPackageNameFromBinaryAndroidManifest(manifest.duplicate());
            int min = ApkUtils.getMinSdkVersionFromBinaryAndroidManifest(manifest.duplicate());
            int target = ApkUtils.getTargetSdkVersionFromBinaryAndroidManifest(manifest.duplicate());
            boolean debug = ApkUtils.getDebuggableFromBinaryAndroidManifest(manifest.duplicate());
            System.out.printf("%s minSdk=%d targetSdk=%d debuggable=%b%n", id, min, target, debug);
            if (!"ai.learnharness.android.matepad".equals(id) || min != 31 || target != 36 || !debug) {
                throw new IllegalStateException("Unexpected manifest");
            }
        }
        ApkVerifier.Result result = new ApkVerifier.Builder(apk)
            .setMinCheckedPlatformVersion(31).setMaxCheckedPlatformVersion(31).build().verify();
        if (!result.isVerified() || result.getSignerCertificates().size() != 1) {
            throw new IllegalStateException("API 31 signature failed " + result.getErrors());
        }
        byte[] cert = result.getSignerCertificates().get(0).getEncoded();
        System.out.println("API 31 signature verified, certificate SHA-256=" +
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(cert)));
    }
}
