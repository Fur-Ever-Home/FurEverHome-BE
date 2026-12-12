package proiect_ispgl.proiect_ispgl.Service;

import java.util.Base64;

public record PhotoDataUrl(String contentType, byte[] bytes) {
    public static final int MAX_LENGTH = 1_000_023;

    public static PhotoDataUrl decode(String dataUrl) {
        if (dataUrl == null || dataUrl.length() > MAX_LENGTH) return null;
        int separator = dataUrl.indexOf(',');
        if (separator < 0) return null;
        byte[] image;
        try {
            image = Base64.getDecoder().decode(dataUrl.substring(separator + 1));
        } catch (IllegalArgumentException invalidBase64) {
            return null;
        }
        if (image.length < 12 || image.length > 750_000) return null;
        String header = dataUrl.substring(0, separator);
        boolean matches = switch (header) {
            case "data:image/jpeg;base64" -> image[0] == (byte) 0xff && image[1] == (byte) 0xd8 && image[2] == (byte) 0xff;
            case "data:image/png;base64" -> image[0] == (byte) 0x89 && image[1] == 'P' && image[2] == 'N'
                    && image[3] == 'G' && image[4] == 13 && image[5] == 10 && image[6] == 26 && image[7] == 10;
            case "data:image/webp;base64" -> image[0] == 'R' && image[1] == 'I' && image[2] == 'F' && image[3] == 'F'
                    && image[8] == 'W' && image[9] == 'E' && image[10] == 'B' && image[11] == 'P';
            default -> false;
        };
        return matches ? new PhotoDataUrl(header.substring(5, header.indexOf(';')), image) : null;
    }
}
