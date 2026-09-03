package net.workBridge.WorkBridge.mapper.admin;

import net.workBridge.WorkBridge.dto.admin.AuditLogResponse;
import net.workBridge.WorkBridge.entity.admin.AuditLog;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class AuditLogMapper {

    public List<AuditLogResponse> convertList(
            List<AuditLog> logs
    ) {

        List<AuditLogResponse> response =
                new ArrayList<>();


        if (logs == null ||
                logs.isEmpty()) {

            return response;
        }


        for (AuditLog log :
                logs) {

            if (log == null) {

                continue;
            }


            response.add(
                    convert(
                            log
                    )
            );
        }


        return response;
    }

    public AuditLogResponse convert(
            AuditLog log
    ) {

        AuditLogResponse response =
                new AuditLogResponse();


        if (log.getId() != null) {

            response.setId(
                    log.getId()
                            .toHexString()
            );
        }


        response.setActorUsername(
                log.getActorUsername()
        );


        response.setActorRole(
                log.getActorRole()
        );


        response.setAction(
                log.getAction()
        );


        response.setEntityType(
                log.getEntityType()
        );


        response.setEntityId(
                log.getEntityId()
        );


        response.setDescription(
                log.getDescription()
        );


        response.setIpAddress(
                log.getIpAddress()
        );


        if (log.getCreatedAt() != null) {

            response.setCreatedAt(
                    log.getCreatedAt()
                            .toString()
            );
        }


        return response;
    }
}
