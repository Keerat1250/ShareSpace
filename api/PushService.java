import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerodeplibs.webpush.PushSubscription;
import com.zerodeplibs.webpush.VAPIDKeyPair;
import com.zerodeplibs.webpush.VAPIDKeyPairs;
import com.zerodeplibs.webpush.httpclient.StandardHttpClientRequestPreparer;
import com.zerodeplibs.webpush.key.PrivateKeySources;
import com.zerodeplibs.webpush.key.PublicKeySources;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Web Push: the server's VAPID keys, the sending of notifications and the hourly
 * check for overdue bookings.
 * Sending happens on its own thread, so a slow push service never holds up
 * requests. That thread takes BACKEND_LOCK only while it uses the database.
 */
public final class PushService {
    private static final Logger LOG = LoggerFactory.getLogger(PushService.class);
    private static final Path KEY_FILE = Path.of("vapid.local.properties"); // ignored by git
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    /** The push services of Chrome, Firefox, Edge and Safari. */
    private static final List<String> PUSH_HOSTS = List.of("fcm.googleapis.com", "jmt17.google.com",
            "push.services.mozilla.com", "notify.windows.com", "push.apple.com");

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private static final ScheduledExecutorService SENDER = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "push-sender");
        thread.setDaemon(true);
        return thread;
    });

    private static VAPIDKeyPair keys; // stays null if the keys cannot be loaded
    private static String subject;

    private PushService() {
    }

    /** Reads the VAPID keys, creating them the first time the server runs. */
    public static void loadKeys() {
        try {
            if (!Files.exists(KEY_FILE)) {
                createKeyFile();
            }
            Properties properties = new Properties();
            try (Reader reader = Files.newBufferedReader(KEY_FILE)) {
                properties.load(reader);
            }
            Base64.Decoder base64 = Base64.getDecoder();
            subject = properties.getProperty("vapid.subject");
            keys = VAPIDKeyPairs.of(
                    PrivateKeySources.ofPKCS8Bytes(base64.decode(properties.getProperty("vapid.privateKey"))),
                    PublicKeySources.ofX509Bytes(base64.decode(properties.getProperty("vapid.publicKey"))));
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            // The exception's text is not logged, in case it quotes the key.
            LOG.error("Web Push is off: could not load {} ({})", KEY_FILE, e.getClass().getSimpleName());
        }
    }

    private static void createKeyFile() throws IOException, GeneralSecurityException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair pair = generator.generateKeyPair();

        Properties properties = new Properties();
        Base64.Encoder base64 = Base64.getEncoder();
        properties.setProperty("vapid.publicKey", base64.encodeToString(pair.getPublic().getEncoded()));
        properties.setProperty("vapid.privateKey", base64.encodeToString(pair.getPrivate().getEncoded()));
        properties.setProperty("vapid.subject", "mailto:admin@sharespace.edu"); // contact for push services
        try (Writer writer = Files.newBufferedWriter(KEY_FILE)) {
            properties.store(writer, "ShareSpace Web Push keys. Keep this file private; never commit it.");
        }
        LOG.info("Created new Web Push keys in {}", KEY_FILE);
    }

    /** The key the browser needs to subscribe, or null if Web Push is off. */
    public static String publicKey() {
        return keys == null ? null : keys.extractPublicKeyInUncompressedFormAsString();
    }

    /**
     * The server posts to whatever address a browser gives it, so only real push
     * services are accepted.
     */
    public static boolean isPushServiceAddress(String endpoint) {
        if (!endpoint.matches("[!-~]+")) { // printable ASCII, as the column requires
            return false;
        }
        try {
            URI uri = URI.create(endpoint);
            String host = uri.getHost();
            return "https".equals(uri.getScheme()) && host != null && uri.getRawUserInfo() == null
                    && (uri.getPort() == -1 || uri.getPort() == 443)
                    && PUSH_HOSTS.stream().anyMatch(h -> host.equals(h) || host.endsWith("." + h));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Saves a notification and pushes it to the user's browsers. Does nothing if
     * the user already has it. Call this while holding BACKEND_LOCK, as every
     * request handler does, and only after the booking change is committed.
     * A problem here is only logged, so it cannot make that change look failed.
     */
    public static void notifyUser(String userId, String bookingId, Notification.Type type, String message) {
        try {
            if (Notification.create(userId, bookingId, type, message) && keys != null) {
                Map<String, String> payload = Map.of("type", type.name(), "bookingId", bookingId, "message", message);
                SENDER.execute(() -> pushToUser(userId, payload));
            }
        } catch (SQLException e) {
            LOG.error("Could not save the {} notification for booking {}", type, bookingId, e);
        }
    }

    /** Looks for overdue bookings now and then every hour, while the server runs. */
    public static void startOverdueChecks() {
        SENDER.scheduleWithFixedDelay(PushService::notifyOverdue, 0, 1, TimeUnit.HOURS);
    }

    /** Safe to repeat: each person is told only once about each overdue booking. */
    private static void notifyOverdue() {
        synchronized (ApiServer.BACKEND_LOCK) {
            try {
                for (Booking booking : Admin.findOverdueBookings(LocalDate.now())) {
                    notifyUser(booking.getStudentId(), booking.getBookingId(), Notification.Type.OVERDUE,
                            booking.getResourceName() + " was due back on " + booking.getEndDate()
                                    + ". Please return it.");
                    notifyUser(booking.getOwnerId(), booking.getBookingId(), Notification.Type.OVERDUE,
                            booking.getStudentName() + " has not returned " + booking.getResourceName()
                                    + ", due on " + booking.getEndDate() + ".");
                }
            } catch (SQLException | RuntimeException e) {
                // Caught so that one failure does not cancel the later checks.
                LOG.error("Could not check for overdue bookings", e);
            }
        }
    }

    private static void pushToUser(String userId, Map<String, String> payload) {
        try {
            String json = new ObjectMapper().writeValueAsString(payload);
            List<BrowserSubscription> browsers;
            synchronized (ApiServer.BACKEND_LOCK) {
                browsers = BrowserSubscription.findByUser(userId);
            }
            for (BrowserSubscription browser : browsers) {
                send(browser, json);
            }
        } catch (JsonProcessingException | SQLException e) {
            LOG.warn("Could not push to user {}", userId, e);
        }
    }

    /** One failed browser is logged and skipped, so the others still get the message. */
    private static void send(BrowserSubscription browser, String json) {
        try {
            PushSubscription.Keys browserKeys = new PushSubscription.Keys();
            browserKeys.setP256dh(browser.p256dh());
            browserKeys.setAuth(browser.auth());
            PushSubscription target = new PushSubscription();
            target.setEndpoint(browser.endpoint());
            target.setKeys(browserKeys);

            HttpRequest request = StandardHttpClientRequestPreparer.getBuilder()
                    .pushSubscription(target)
                    .vapidJWTExpiresAfter(15, TimeUnit.MINUTES)
                    .vapidJWTSubject(subject)
                    .pushMessage(json) // encrypted for this browser only
                    .ttl(1, TimeUnit.DAYS)
                    .urgencyNormal()
                    .build(keys)
                    .toRequestBuilder()
                    .timeout(TIMEOUT)
                    .build();

            int status = HTTP.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status == 404 || status == 410) { // the browser unsubscribed or the subscription expired
                synchronized (ApiServer.BACKEND_LOCK) {
                    BrowserSubscription.deleteExpired(browser.endpoint());
                }
            } else if (status >= 300) {
                LOG.warn("Push service refused a notification with status {}", status);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | SQLException | RuntimeException e) {
            // The address is not logged: anyone holding it could push to that browser.
            LOG.warn("Could not send a push notification ({})", e.getClass().getSimpleName());
        }
    }
}
