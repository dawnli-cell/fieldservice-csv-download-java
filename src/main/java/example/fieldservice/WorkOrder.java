package example.fieldservice;

import java.util.List;

public record WorkOrder(
        String id,
        String address,
        String dispatchStatus,
        String technicianFollowUp,
        List<String> photoKeys) {
}
