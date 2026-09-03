package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.util.Map;

@Data
public class AdminWorkerLocationResponse {

    private Map<String, Long> workersByCity;

    private Map<String, Long> workersByProfession;

}
