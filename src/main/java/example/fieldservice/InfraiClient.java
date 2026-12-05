package example.fieldservice;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InfraiClient {
    // The reusable capability idiom is infrai.storage.object.presign.
    private static final String BASE_URL = "https://api.infrai.cc/v1";
    private final HttpClient http;
    private final String key;
    private static final Pattern OK_FIELD = Pattern.compile("\\\"ok\\\"\\s*:\\s*(true|false)");
    private static final Pattern ERROR_FIELD = Pattern.compile("\\\"error\\\"\\s*:\\s*(null|\\\"(?:\\\\.|[^\\\"])*\\\")");

    public InfraiClient(HttpClient http, String key) {
        this.http = http;
        this.key = key;
    }

    public String createBucket(String bucket) throws IOException, InterruptedException {
        return call("POST", "/storage/bucket/create", "{\"name\":\"" + json(bucket) + "\"}");
    }

    public String presignGet(String bucket, String objectKey) throws IOException, InterruptedException {
        String path = "/storage/object/presign/" + encode(bucket) + "/" + encode(objectKey);
        return call("POST", path, "{\"op\":\"get\",\"expires_seconds\":900,\"response_disposition\":\"attachment\",\"idempotency_key\":\"" + json("get:" + bucket + ":" + objectKey + ":" + UUID.randomUUID()) + "\"}");
    }

    public void uploadObject(String bucket, String objectKey, String content) throws IOException, InterruptedException {
        String path = "/storage/object/presign/" + encode(bucket) + "/" + encode(objectKey);
        String envelope = call("POST", path, "{\"op\":\"put\",\"content_type\":\"text/csv\",\"idempotency_key\":\"" + json("put:" + bucket + ":" + objectKey + ":" + UUID.randomUUID()) + "\"}");
        Matcher matcher = Pattern.compile("\\\"url\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"").matcher(envelope);
        if (!matcher.find()) {
            throw new IOException("Infrai presign response missing upload URL");
        }
        String uploadUrl = matcher.group(1).replace("\\\\\"", "\"").replace("\\\\\\", "\\");
        HttpRequest request = HttpRequest.newBuilder(URI.create(uploadUrl))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "text/csv")
                .PUT(HttpRequest.BodyPublishers.ofString(content))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Object upload rejected: HTTP " + response.statusCode());
        }
    }

    public String renderExportDocument(String html, String bucket, String objectKey) throws IOException, InterruptedException {
        String store = "{\"bucket\":\"" + json(bucket) + "\",\"key\":\"" + json(objectKey) + "\"}";
        String body = "{\"html\":\"" + json(html) + "\",\"page_size\":\"A4\",\"orientation\":\"portrait\",\"store\":" + store + "}";
        return call("POST", "/pdf/generate", body);
    }

    private String call(String method, String path, String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + key)
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        String envelope = response.body();
        boolean ok = readBooleanField(envelope, "ok");
        if (response.statusCode() < 200 || response.statusCode() >= 300 || !ok) {
            throw new IOException("Infrai request rejected: " + readError(envelope));
        }
        return envelope;
    }

    private static boolean readBooleanField(String envelope, String field) throws IOException {
        Matcher matcher = OK_FIELD.matcher(envelope);
        if (!matcher.find()) {
            throw new IOException("Infrai response missing boolean field: " + field);
        }
        return Boolean.parseBoolean(matcher.group(1));
    }

    private static String readError(String envelope) {
        Matcher matcher = ERROR_FIELD.matcher(envelope);
        return matcher.find() ? matcher.group(1) : envelope;
    }

    private static String json(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
    }
}
