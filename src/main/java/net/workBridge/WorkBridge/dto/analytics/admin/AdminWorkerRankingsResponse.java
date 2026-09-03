package net.workBridge.WorkBridge.dto.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.publicapi.TopWorkerResponse;
import lombok.Data;

import java.util.List;

@Data
public class AdminWorkerRankingsResponse {

    private List<TopWorkerResponse> topRatedWorkers;

    private List<TopWorkerResponse> lowestRatedWorkers;

    private List<TopWorkerResponse> mostCompletedWorkers;

    private List<TopWorkerResponse> mostReviewedWorkers;

}
