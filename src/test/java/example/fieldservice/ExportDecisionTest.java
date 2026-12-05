package example.fieldservice;

import java.util.List;

public final class ExportDecisionTest {
    public static void main(String[] args) {
        WorkOrder order = new WorkOrder("WO-7", "Campus A", "assigned", "Return with a filter", List.of("one.jpg", "two.jpg"));
        String csv = ExportDecision.csvFor(order).csv();
        String expected = "work_order_id,address,dispatch_status,technician_follow_up,photo_count\n\"WO-7\",\"Campus A\",\"assigned\",\"Return with a filter\",2\n";
        if (!expected.equals(csv)) {
            throw new AssertionError("The export decision changed: " + csv);
        }
        System.out.println("ExportDecisionTest passed");
    }
}
