package example.fieldservice;

import java.io.IOException;
import java.net.http.HttpClient;

public final class ExportService {
    private final InfraiClient infrai;
    private final String bucket;

    public ExportService(InfraiClient infrai, String bucket) {
        this.infrai = infrai;
        this.bucket = bucket;
    }

    public String export(WorkOrder order) throws IOException, InterruptedException {
        CsvExport export = ExportDecision.csvFor(order);
        infrai.createBucket(bucket);
        infrai.uploadObject(bucket, export.fileKey(), export.csv());
        infrai.renderExportDocument("<h1>Work order " + order.id() + "</h1><pre>" + export.csv() + "</pre>", bucket, export.fileKey());
        return infrai.presignGet(bucket, export.fileKey());
    }

    public static ExportService fromEnvironment() {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("Set INFRAI_API_KEY before running the example");
        }
        String bucket = System.getenv().getOrDefault("INFRAI_EXPORT_BUCKET", "fieldservice-exports");
        if (bucket.isBlank()) {
            throw new IllegalStateException("INFRAI_EXPORT_BUCKET must not be blank");
        }
        return new ExportService(new InfraiClient(HttpClient.newHttpClient(), key), bucket);
    }
}
