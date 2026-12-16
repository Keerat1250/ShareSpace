import io.javalin.http.Context;
import io.javalin.http.UploadedFile;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Keeps the photos owners upload as files in uploads/resources.
 * The database stores only the filename. Names are always generated here, never
 * taken from the browser, so a request cannot reach any other file.
 */
public final class ImageStore {
    public static final int MAX_BYTES = 5 * 1024 * 1024;
    public static final String TOO_LARGE = "The image cannot be larger than 5 MB.";

    private static final Logger LOG = LoggerFactory.getLogger(ImageStore.class);
    private static final Path FOLDER = Path.of("uploads", "resources").toAbsolutePath().normalize();
    private static final String URL_PREFIX = "/api/resource-images/";

    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "jpg", "image/jpeg", "png", "image/png", "webp", "image/webp");
    private static final Pattern GENERATED_NAME =
            Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(jpg|png|webp)");

    private ImageStore() {
    }

    /** Checks the upload and writes it to disk. Returns the new filename. */
    public static String save(UploadedFile upload) throws IOException {
        byte[] bytes;
        try (InputStream in = upload.content()) {
            bytes = in.readNBytes(MAX_BYTES + 1);
        }
        if (bytes.length > MAX_BYTES) {
            throw new ApiException(413, TOO_LARGE);
        }
        String type = imageType(bytes);
        if (type == null) {
            throw new ApiException(400, "The image must be a valid JPG, PNG or WebP file.");
        }

        Files.createDirectories(FOLDER);
        String filename = UUID.randomUUID() + "." + type;
        try {
            Files.write(FOLDER.resolve(filename), bytes);
        } catch (IOException e) {
            delete(filename); // do not leave half a file behind
            throw e;
        }
        return filename;
    }

    /** Removes a stored image. A failure is only logged: the resource itself is already settled. */
    public static void delete(String filename) {
        if (filename == null || !GENERATED_NAME.matcher(filename).matches()) {
            return;
        }
        try {
            Files.deleteIfExists(FOLDER.resolve(filename));
        } catch (IOException e) {
            LOG.warn("Could not delete image {}", filename, e);
        }
    }

    /** The address the browser loads the image from, or null when there is no image. */
    public static String urlFor(String filename) {
        return filename == null ? null : URL_PREFIX + filename;
    }

    /** Public, like the catalogue. */
    public static void serve(Context ctx) throws IOException {
        String filename = ctx.pathParam("filename");
        if (!GENERATED_NAME.matcher(filename).matches() || !Files.isRegularFile(FOLDER.resolve(filename))) {
            throw new ApiException(404, "Image not found.");
        }
        ctx.contentType(CONTENT_TYPES.get(filename.substring(filename.lastIndexOf('.') + 1)));
        ctx.header("X-Content-Type-Options", "nosniff");
        ctx.header("Cache-Control", "public, max-age=86400");
        ctx.result(Files.readAllBytes(FOLDER.resolve(filename)));
    }

    // ----- Content checks: the name and type sent by the browser are not trusted -----

    private static String imageType(byte[] b) {
        if (startsWith(b, 0, 0xFF, 0xD8, 0xFF)) {
            return hasReadableSize(b) ? "jpg" : null;
        }
        if (startsWith(b, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return hasReadableSize(b) ? "png" : null;
        }
        // Java cannot read WebP, so check its container: RIFF, length, WEBP, then a VP8 chunk.
        if (b.length >= 30 && startsWith(b, 0, 'R', 'I', 'F', 'F') && startsWith(b, 8, 'W', 'E', 'B', 'P')) {
            String chunk = new String(b, 12, 4, StandardCharsets.US_ASCII);
            return chunk.equals("VP8 ") || chunk.equals("VP8L") || chunk.equals("VP8X") ? "webp" : null;
        }
        return null;
    }

    private static boolean startsWith(byte[] b, int offset, int... expected) {
        if (b.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((b[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    /** Reads only the image header, so a huge picture cannot use up the memory. */
    private static boolean hasReadableSize(byte[] bytes) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return false;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                return reader.getWidth(0) > 0 && reader.getHeight(0) > 0;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }
}
