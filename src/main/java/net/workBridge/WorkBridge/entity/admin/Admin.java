package net.workBridge.WorkBridge.entity.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@Document(collection = "admin")
public class Admin {

    @Id
    private ObjectId id;


    @Indexed(name = "admin_userName_unique_sparse", unique = true, sparse = true)
    private String userName;


    /*
     * Password can be accepted from a request body when the
     * existing admin update endpoint needs it.
     *
     * WRITE_ONLY prevents the password from ever being
     * serialized into JSON responses.
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;


    /*
     * true  = admin can login
     * false = admin is disabled
     */
    private boolean active = true;
}
