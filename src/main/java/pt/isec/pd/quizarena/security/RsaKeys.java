package pt.isec.pd.quizarena.security;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

// RSA key pair used to sign (private key) and verify (public key) the JWT tokens (RS256).
// The keys are saved to files, so tokens are still valid after the server restarts.
public class RsaKeys {

    private static final Path KEYS_DIR = Path.of("keys");
    private static final Path PRIVATE_FILE = KEYS_DIR.resolve("jwt-private.key");
    private static final Path PUBLIC_FILE = KEYS_DIR.resolve("jwt-public.key");

    private final RSAPublicKey publicKey;
    private final RSAPrivateKey privateKey;

    public RsaKeys() {
        try {
            if (Files.exists(PRIVATE_FILE) && Files.exists(PUBLIC_FILE)) {
                // Load the keys created on a previous run
                KeyFactory factory = KeyFactory.getInstance("RSA");
                byte[] privateBytes = Files.readAllBytes(PRIVATE_FILE);
                byte[] publicBytes = Files.readAllBytes(PUBLIC_FILE);
                privateKey = (RSAPrivateKey) factory.generatePrivate(new PKCS8EncodedKeySpec(privateBytes));
                publicKey = (RSAPublicKey) factory.generatePublic(new X509EncodedKeySpec(publicBytes));
            } else {
                // First run: create a new 2048-bit key pair and save it
                KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
                generator.initialize(2048);
                KeyPair keyPair = generator.generateKeyPair();
                privateKey = (RSAPrivateKey) keyPair.getPrivate();
                publicKey = (RSAPublicKey) keyPair.getPublic();

                Files.createDirectories(KEYS_DIR);
                Files.write(PRIVATE_FILE, privateKey.getEncoded());
                Files.write(PUBLIC_FILE, publicKey.getEncoded());
            }
        } catch (Exception e) {
            throw new IllegalStateException("Error loading RSA keys", e);
        }
    }

    public RSAPublicKey getPublicKey() {
        return publicKey;
    }

    public RSAPrivateKey getPrivateKey() {
        return privateKey;
    }
}
