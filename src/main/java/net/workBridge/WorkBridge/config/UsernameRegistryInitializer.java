package net.workBridge.WorkBridge.config;

import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.util.List;
import net.workBridge.WorkBridge.entity.auth.UsernameRegistry;

@Component
public class UsernameRegistryInitializer
        implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(
                    UsernameRegistryInitializer.class
            );


    @Autowired
    private MongoTemplate mongoTemplate;


    @Override
    public void run(
            String... args
    ) {

        log.info(
                "Starting username registry initialization."
        );


        initializeUsers();

        initializeWorkers();

        initializeAdmins();


        log.info(
                "Username registry initialization completed."
        );
    }


    // ====================================================
    // USERS
    // ====================================================

    private void initializeUsers() {

        List<Document> users =
                mongoTemplate.findAll(
                        Document.class,
                        "user"
                );


        for (Document user :
                users) {

            String userName =
                    user.getString(
                            "userName"
                    );


            addToRegistry(
                    userName,
                    "USER"
            );
        }
    }


    // ====================================================
    // WORKERS
    // ====================================================

    private void initializeWorkers() {

        List<Document> workers =
                mongoTemplate.findAll(
                        Document.class,
                        "worker"
                );


        for (Document worker :
                workers) {

            String userName =
                    worker.getString(
                            "userName"
                    );


            addToRegistry(
                    userName,
                    "WORKER"
            );
        }
    }


    // ====================================================
    // ADMINS
    // ====================================================

    private void initializeAdmins() {

        List<Document> admins =
                mongoTemplate.findAll(
                        Document.class,
                        "admin"
                );


        for (Document admin :
                admins) {

            String userName =
                    admin.getString(
                            "userName"
                    );


            addToRegistry(
                    userName,
                    "ADMIN"
            );
        }
    }


    // ====================================================
    // ADD USERNAME TO REGISTRY
    // ====================================================

    private void addToRegistry(
            String userName,
            String role
    ) {

        if (userName == null ||
                userName.isBlank()) {

            return;
        }


        String cleanUsername =
                userName
                        .trim()
                        .toLowerCase();


        // ------------------------------------------------
        // Check existing registry entry
        // ------------------------------------------------

        Query query =
                new Query(
                        Criteria.where("userName")
                                .is(
                                        cleanUsername
                                )
                );


        Document existing =
                mongoTemplate.findOne(
                        query,
                        Document.class,
                        "UsernameRegistry"
                );


        if (existing != null) {

            return;
        }


        // ------------------------------------------------
        // Create registry document
        // ------------------------------------------------

        Document registry =
                new Document();


        registry.put(
                "userName",
                cleanUsername
        );


        registry.put(
                "role",
                role
        );


        // ------------------------------------------------
        // Save
        // ------------------------------------------------

        try {

            mongoTemplate.insert(
                    registry,
                    "UsernameRegistry"
            );

        } catch (DuplicateKeyException exception) {

            /*
             * Another application thread or instance may have
             * inserted the same username at the same time.
             *
             * The unique MongoDB index remains the final protection.
             */
            log.debug(
                    "Username {} was already present in the registry.",
                    cleanUsername
            );
        }
    }
}
