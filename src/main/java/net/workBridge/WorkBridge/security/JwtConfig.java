package net.workBridge.WorkBridge.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
public class JwtConfig {

    private final JwtProperties jwtProperties;


    public JwtConfig(
            JwtProperties jwtProperties
    ) {
        this.jwtProperties =
                jwtProperties;
    }


    // ====================================================
    // JWT SECRET KEY
    // ====================================================

    @Bean
    public SecretKey jwtSecretKey() {

        String secret =
                jwtProperties.getSecret();


        if (secret == null ||
                secret.isBlank()) {

            throw new IllegalStateException(
                    "WORKBRIDGE_JWT_SECRET is not configured."
            );
        }


        byte[] decodedSecret;

        try {

            decodedSecret =
                    Base64.getDecoder().decode(
                            secret
                    );

        } catch (IllegalArgumentException exception) {

            throw new IllegalStateException(
                    "WORKBRIDGE_JWT_SECRET must be Base64 encoded.",
                    exception
            );
        }


        /*
         * HS256 uses a 256-bit key.
         *
         * Requiring at least 32 bytes prevents accidentally using
         * a short and weak secret.
         */
        if (decodedSecret.length < 32) {

            throw new IllegalStateException(
                    "WORKBRIDGE_JWT_SECRET must contain at least 32 decoded bytes."
            );
        }


        return new SecretKeySpec(
                decodedSecret,
                "HmacSHA256"
        );
    }


    // ====================================================
    // JWT ENCODER
    // ====================================================

    @Bean
    public JwtEncoder jwtEncoder(
            SecretKey jwtSecretKey
    ) {

        return NimbusJwtEncoder
                .withSecretKey(
                        jwtSecretKey
                )
                .algorithm(
                        MacAlgorithm.HS256
                )
                .build();
    }


    // ====================================================
    // JWT DECODER
    // ====================================================

    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey jwtSecretKey
    ) {

        NimbusJwtDecoder decoder =
                NimbusJwtDecoder
                        .withSecretKey(
                                jwtSecretKey
                        )
                        .macAlgorithm(
                                MacAlgorithm.HS256
                        )
                        .build();


        /*
         * Validate standard JWT timestamps and require the
         * configured issuer.
         */
        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(
                        jwtProperties.getIssuer()
                )
        );


        return decoder;
    }
}
