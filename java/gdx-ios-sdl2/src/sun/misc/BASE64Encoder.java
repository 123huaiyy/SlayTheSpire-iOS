package sun.misc;

import java.util.Base64;

public class BASE64Encoder {
    public String encode(byte[] bytes) {
        return bytes == null ? "" : Base64.getEncoder().encodeToString(bytes);
    }

    public String encodeBuffer(byte[] bytes) {
        return encode(bytes);
    }
}
