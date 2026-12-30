import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.jar.JarFile;

class VerifyBundle {
    public static void main(String[] args) throws Exception {
        try (var jar = new JarFile(args[0], true)) {
            if (jar.getEntry("BundleConfig.pb") == null) throw new SecurityException("Missing bundle config");
            var sha = MessageDigest.getInstance("SHA-256");
            for (var entry : jar.stream().toList()) {
                if (entry.isDirectory() || entry.getName().matches("(?i)META-INF/(MANIFEST\\.MF|[^/]+\\.(SF|RSA|DSA|EC))")) continue;
                // JarFile verifies digests as entries are read to EOF.
                try (var input = jar.getInputStream(entry)) {
                    input.transferTo(OutputStream.nullOutputStream());
                }
                var signers = entry.getCodeSigners();
                if (signers == null || signers.length != 1) throw new SecurityException(entry.getName());
                var cert = signers[0].getSignerCertPath().getCertificates().getFirst();
                if (!HexFormat.of().formatHex(sha.digest(cert.getEncoded())).equals(args[1])) {
                    throw new SecurityException("Unexpected signing certificate");
                }
            }
        }
    }
}
