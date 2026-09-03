package net.workBridge.WorkBridge.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.session.data.redis.config.annotation.web.http.EnableRedisIndexedHttpSession;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

@Configuration
@EnableRedisIndexedHttpSession(
        maxInactiveIntervalInSeconds = 1800
)
public class RedisSessionConfig {

    @Value("${workbridge.security.secure-cookies:false}")
    private boolean secureCookies;


    // ====================================================
    // SESSION COOKIE
    // ====================================================

    @Bean
    public CookieSerializer cookieSerializer() {

        DefaultCookieSerializer serializer =
                new DefaultCookieSerializer();


        serializer.setCookieName(
                "WORKBRIDGE_SESSION"
        );


        serializer.setUseHttpOnlyCookie(
                true
        );


        serializer.setSameSite(
                "Lax"
        );


        serializer.setUseSecureCookie(
                secureCookies
        );


        serializer.setCookiePath(
                "/"
        );


        return serializer;
    }
}
