package sun.misc;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class BASE64Decoder {
    public byte[] decodeBuffer(String encoded) throws IOException {
        if (encoded == null) return new byte[0];
        String cleaned = encoded.replaceAll("\\s+", "");
        return Base64.getDecoder().decode(cleaned);
    }

    public byte[] decodeBuffer(InputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) baos.write(buf, 0, n);
        return decodeBuffer(new String(baos.toByteArray(), StandardCharsets.US_ASCII));
    }
}
