package net.workBridge.WorkBridge.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.MapSession;
import org.springframework.session.Session;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class SessionRepositoryConfig {

    @Bean
    @ConditionalOnMissingBean(FindByIndexNameSessionRepository.class)
    public FindByIndexNameSessionRepository<? extends Session> sessionRepository() {
        return new InMemorySessionRepository();
    }

    private static final class InMemorySessionRepository
            implements FindByIndexNameSessionRepository<Session> {

        private final Map<String, Session> sessions =
                new ConcurrentHashMap<>();

        private final Map<String, String> principalIndex =
                new ConcurrentHashMap<>();

        @Override
        public Session createSession() {
            return new MapSession();
        }

        @Override
        public void save(Session session) {
            sessions.put(session.getId(), session);

            if (session.getAttribute("principalName") != null) {
                principalIndex.put(
                        session.getAttribute("principalName").toString(),
                        session.getId()
                );
            }
        }

        @Override
        public Session findById(String id) {
            return sessions.get(id);
        }

        @Override
        public Map<String, Session> findByPrincipalName(String principalName) {
            return findByIndexNameAndIndexValue(
                    "principalName",
                    principalName
            );
        }

        @Override
        public Map<String, Session> findByIndexNameAndIndexValue(
                String indexName,
                String indexValue
        ) {
            Map<String, Session> result = new ConcurrentHashMap<>();
            if (indexName == null || indexValue == null) {
                return result;
            }

            sessions.forEach((id, session) -> {
                Object value = session.getAttribute(indexName);
                if (indexValue.equals(String.valueOf(value))) {
                    result.put(id, session);
                }
            });
            return result;
        }

        @Override
        public void deleteById(String id) {
            Session removed = sessions.remove(id);
            if (removed != null) {
                principalIndex.entrySet().removeIf(entry ->
                        entry.getValue().equals(id)
                );
            }
        }
    }
}
