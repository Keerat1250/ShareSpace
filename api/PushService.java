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

public final class PushService {
    private static final Logger LOG = LoggerFactory.getLogger(PushService.class);
    private static final Path KEY_FILE = Path.of("vapid.local.properties");
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private static final List<String> PUSH_HOSTS = List.of("fcm.googleapis.com", "jmt17.google.com",
            "push.services.mozilla.com", "notify.windows.com", "push.apple.com");

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private static final ScheduledExecutorService SENDER = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "push-sender");
        thread.setDaemon(true);
        return thread;
    });

    private static VAPIDKeyPair keys;
    private static String subject;

    private PushService() {
    }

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
        properties.setProperty("vapid.subject", "mailto:admin@sharespace.edu");
        try (Writer writer = Files.newBufferedWriter(KEY_FILE)) {
            properties.store(writer, "ShareSpace Web Push keys. Keep this file private; never commit it.");
        }
        LOG.info("Created new Web Push keys in {}", KEY_FILE);
    }

    public static String publicKey() {
        return keys == null ? null : keys.extractPublicKeyInUncompressedFormAsString();
    }

    public static boolean isPushServiceAddress(String endpoint) {
        if (!endpoint.matches("[!-~]+")) {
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

    public static void startOverdueChecks() {
        SENDER.scheduleWithFixedDelay(PushService::notifyOverdue, 0, 1, TimeUnit.HOURS);
    }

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
                    .pushMessage(json)
                    .ttl(1, TimeUnit.DAYS)
                    .urgencyNormal()
                    .build(keys)
                    .toRequestBuilder()
                    .timeout(TIMEOUT)
                    .build();

            int status = HTTP.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status == 404 || status == 410) {
                synchronized (ApiServer.BACKEND_LOCK) {
                    BrowserSubscription.deleteExpired(browser.endpoint());
                }
            } else if (status >= 300) {
                LOG.warn("Push service refused a notification with status {}", status);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | SQLException | RuntimeException e) {
            LOG.warn("Could not send a push notification ({})", e.getClass().getSimpleName());
        }
    }
}
