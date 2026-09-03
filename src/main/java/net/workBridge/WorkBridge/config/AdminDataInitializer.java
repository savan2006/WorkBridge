package net.workBridge.WorkBridge.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

@Component
public class AdminDataInitializer
        implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(
                    AdminDataInitializer.class
            );


    @Autowired
    private MongoTemplate mongoTemplate;


    @Override
    public void run(
            String... args
    ) {

        Query query =
                new Query(
                        Criteria.where("active")
                                .exists(false)
                );


        Update update =
                new Update()
                        .set(
                                "active",
                                true
                        );


        var result =
                mongoTemplate.updateMulti(
                        query,
                        update,
                        "admin"
                );


        if (result.getModifiedCount() > 0) {

            log.info(
                    "Updated {} existing admins with active=true.",
                    result.getModifiedCount()
            );

        } else {

            log.debug(
                    "No existing admins required active-field migration."
            );
        }
    }
}
