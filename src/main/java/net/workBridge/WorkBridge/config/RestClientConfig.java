package net.workBridge.WorkBridge.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestClientConfig {

    @Bean
    public RestTemplate geoCodingRestTemplate() {

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        /*
         * Maximum time allowed to establish the connection.
         */
        factory.setConnectTimeout(5000);

        /*
         * Maximum time allowed while waiting for the response.
         */
        factory.setReadTimeout(5000);


        return new RestTemplate(
                factory
        );
    }


    @Bean
    public RestTemplate smsRestTemplate() {

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(5000);
        factory.setReadTimeout(5000);

        return new RestTemplate(
                factory
        );
    }
}
