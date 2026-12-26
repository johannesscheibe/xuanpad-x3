import com.android.apksig.ApkSigner;
import java.io.File;
import java.util.List;
import sun.security.tools.keytool.CertAndKeyGen;
import sun.security.x509.X500Name;

class Sign {
    public static void main(String[] args) throws Exception {
        CertAndKeyGen key = new CertAndKeyGen("RSA", "SHA256withRSA");
        key.generate(3072);
        var cert = key.getSelfCertificate(new X500Name("CN=BeamerCheck"), 315360000L);
        var signer = new ApkSigner.SignerConfig.Builder("local", key.getPrivateKey(), List.of(cert)).build();
        new ApkSigner.Builder(List.of(signer)).setInputApk(new File(args[0]))
            .setOutputApk(new File(args[1])).build().sign();
    }
}
