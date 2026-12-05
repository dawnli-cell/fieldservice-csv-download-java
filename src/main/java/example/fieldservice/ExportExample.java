package example.fieldservice;

import java.util.List;

public final class ExportExample {
    private ExportExample() {
    }

    public static void main(String[] args) throws Exception {
        WorkOrder order = new WorkOrder("WO-7", "18 Learning Lane", "assigned",
                "Call the site manager after the replacement", List.of("photos/WO-7-before.jpg", "photos/WO-7-after.jpg"));
        String envelope = ExportService.fromEnvironment().export(order);
        System.out.println("Export request accepted; download response: " + envelope);
    }
}
