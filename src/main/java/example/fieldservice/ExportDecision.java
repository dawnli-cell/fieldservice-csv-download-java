package example.fieldservice;

import java.util.List;

public final class ExportDecision {
    private ExportDecision() {
    }

    public static List<String> columns(WorkOrder order) {
        return List.of("work_order_id", "address", "dispatch_status", "technician_follow_up", "photo_count");
    }

    public static CsvExport csvFor(WorkOrder order) {
        String followUp = order.technicianFollowUp() == null ? "" : order.technicianFollowUp();
        String row = String.join(",", quote(order.id()), quote(order.address()), quote(order.dispatchStatus()),
                quote(followUp), Integer.toString(order.photoKeys().size()));
        return new CsvExport(String.join(",", columns(order)) + "\n" + row + "\n", "exports/" + order.id() + ".csv");
    }

    private static String quote(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
