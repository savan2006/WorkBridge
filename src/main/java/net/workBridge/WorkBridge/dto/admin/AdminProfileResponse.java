package net.workBridge.WorkBridge.dto.admin;

import lombok.Data;

@Data
public class AdminProfileResponse {

    private String id;

    private String userName;

    private boolean active;
}
