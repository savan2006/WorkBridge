package net.workBridge.WorkBridge.service.location;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class GeoCordingService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    GeoCordingService.class
            );


    private final String apiKey;

    private final RestTemplate restTemplate;


    public GeoCordingService(
            @Value("${geoapify.api-key}") String apiKey
    ) {

        if (apiKey == null ||
                apiKey.isBlank()) {

            throw new IllegalStateException(
                    "GEOAPIFY_API_KEY is not configured."
            );
        }


        this.apiKey =
                apiKey.trim();


        SimpleClientHttpRequestFactory
                requestFactory =
                new SimpleClientHttpRequestFactory();


        requestFactory.setConnectTimeout(
                Duration.ofSeconds(5)
        );


        requestFactory.setReadTimeout(
                Duration.ofSeconds(10)
        );


        this.restTemplate =
                new RestTemplate(
                        requestFactory
                );
    }


    // ====================================================
    // GET LATITUDE / LONGITUDE
    // ====================================================

    public double[] getLatLong(
            String houseNumber,
            String street,
            String areaName,
            String city,
            String state,
            Integer pincode,
            String country
    ) {

        GeocodeResult result =
                tryStructured(
                        houseNumber,
                        street,
                        areaName,
                        city,
                        state,
                        pincode,
                        country
                );


        // ------------------------------------------------
        // Free-text fallback
        // ------------------------------------------------

        if (result == null ||
                result.confidence() < 0.5) {

            GeocodeResult textResult =
                    tryFreeText(
                            houseNumber,
                            street,
                            areaName,
                            city,
                            state,
                            pincode,
                            country
                    );


            if (textResult != null &&
                    (
                            result == null ||
                                    textResult.confidence()
                                            > result.confidence()
                    )
            ) {

                result =
                        textResult;
            }
        }


        if (result == null) {

            throw new IllegalArgumentException(
                    "Address could not be located."
            );
        }


        return new double[]{
                result.lat(),
                result.lon()
        };
    }


    // ====================================================
    // STRUCTURED GEOCODING
    // ====================================================

    private GeocodeResult tryStructured(
            String houseNumber,
            String street,
            String areaName,
            String city,
            String state,
            Integer pincode,
            String country
    ) {

        UriComponentsBuilder builder =
                UriComponentsBuilder
                        .fromUriString(
                                "https://api.geoapify.com/v1/geocode/search"
                        )
                        .queryParam(
                                "city",
                                city
                        )
                        .queryParam(
                                "country",
                                country
                        )
                        .queryParam(
                                "filter",
                                "countrycode:in"
                        )
                        .queryParam(
                                "limit",
                                3
                        )
                        .queryParam(
                                "format",
                                "json"
                        )
                        .queryParam(
                                "apiKey",
                                apiKey
                        );


        if (isNotBlank(houseNumber)) {

            builder.queryParam(
                    "housenumber",
                    houseNumber
            );
        }


        String streetCombined =
                combine(
                        street,
                        areaName
                );


        if (isNotBlank(streetCombined)) {

            builder.queryParam(
                    "street",
                    streetCombined
            );
        }


        if (isNotBlank(state)) {

            builder.queryParam(
                    "state",
                    state
            );
        }


        if (pincode != null) {

            builder.queryParam(
                    "postcode",
                    pincode.toString()
            );
        }


        return callAndParseBest(
                builder
                        .build()
                        .encode()
                        .toUriString()
        );
    }


    // ====================================================
    // FREE-TEXT GEOCODING
    // ====================================================

    private GeocodeResult tryFreeText(
            String houseNumber,
            String street,
            String areaName,
            String city,
            String state,
            Integer pincode,
            String country
    ) {

        String fullAddress =
                List.of(
                                houseNumber,
                                street,
                                areaName,
                                city,
                                state,
                                pincode != null
                                        ? pincode.toString()
                                        : null,
                                country
                        )
                        .stream()
                        .filter(
                                this::isNotBlank
                        )
                        .collect(
                                Collectors.joining(
                                        ", "
                                )
                        );


        String url =
                UriComponentsBuilder
                        .fromUriString(
                                "https://api.geoapify.com/v1/geocode/search"
                        )
                        .queryParam(
                                "text",
                                fullAddress
                        )
                        .queryParam(
                                "filter",
                                "countrycode:in"
                        )
                        .queryParam(
                                "limit",
                                3
                        )
                        .queryParam(
                                "format",
                                "json"
                        )
                        .queryParam(
                                "apiKey",
                                apiKey
                        )
                        .build()
                        .encode()
                        .toUriString();


        return callAndParseBest(
                url
        );
    }


    // ====================================================
    // CALL GEOAPIFY
    // ====================================================

    @SuppressWarnings("unchecked")
    private GeocodeResult callAndParseBest(
            String url
    ) {

        try {

            /*
             * Never log the complete URL because the API key is
             * passed as a query parameter.
             */
            log.debug(
                    "Calling Geoapify geocoding service."
            );


            ResponseEntity<Map>
                    response =
                    restTemplate.getForEntity(
                            url,
                            Map.class
                    );


            if (!response.getStatusCode()
                    .is2xxSuccessful()) {

                log.warn(
                        "Geoapify returned HTTP status {}.",
                        response.getStatusCode()
                                .value()
                );


                return null;
            }


            Map<String, Object> body =
                    response.getBody();


            if (body == null ||
                    !body.containsKey(
                            "results"
                    )) {

                log.warn(
                        "Geoapify returned an unexpected response."
                );


                return null;
            }


            List<Map<String, Object>> results =
                    (List<Map<String, Object>>)
                            body.get(
                                    "results"
                            );


            if (results == null ||
                    results.isEmpty()) {

                return null;
            }


            Map<String, Object> best =
                    results.get(
                            0
                    );


            double bestConfidence =
                    extractConfidence(
                            best
                    );


            for (Map<String, Object> candidate :
                    results) {

                double confidence =
                        extractConfidence(
                                candidate
                        );


                if (confidence >
                        bestConfidence) {

                    best =
                            candidate;


                    bestConfidence =
                            confidence;
                }
            }


            Object latitudeValue =
                    best.get(
                            "lat"
                    );


            Object longitudeValue =
                    best.get(
                            "lon"
                    );


            if (!(latitudeValue
                    instanceof Number) ||
                    !(longitudeValue
                            instanceof Number)) {

                log.warn(
                        "Geoapify response did not contain valid coordinates."
                );


                return null;
            }


            double lat =
                    ((Number)
                            latitudeValue)
                            .doubleValue();


            double lon =
                    ((Number)
                            longitudeValue)
                            .doubleValue();


            String formatted =
                    best.get(
                            "formatted"
                    ) == null
                            ? null
                            : String.valueOf(
                            best.get(
                                    "formatted"
                            )
                    );


            log.info(
                    "Geoapify matched an address. lat={}, lon={}, confidence={}",
                    lat,
                    lon,
                    bestConfidence
            );


            return new GeocodeResult(
                    lat,
                    lon,
                    formatted,
                    bestConfidence
            );

        } catch (ResourceAccessException exception) {

            log.warn(
                    "Geoapify request timed out or could not connect."
            );


            return null;

        } catch (Exception exception) {

            log.error(
                    "Geoapify geocoding request failed.",
                    exception
            );


            return null;
        }
    }


    // ====================================================
    // CONFIDENCE
    // ====================================================

    @SuppressWarnings("unchecked")
    private double extractConfidence(
            Map<String, Object> result
    ) {

        Object rankObject =
                result.get(
                        "rank"
                );


        if (rankObject instanceof Map) {

            Map<String, Object> rank =
                    (Map<String, Object>)
                            rankObject;


            Object confidence =
                    rank.get(
                            "confidence"
                    );


            if (confidence instanceof Number) {

                return (
                        (Number)
                                confidence
                ).doubleValue();
            }
        }


        return 0.0;
    }


    // ====================================================
    // COMBINE ADDRESS PARTS
    // ====================================================

    private String combine(
            String first,
            String second
    ) {

        if (isNotBlank(first) &&
                isNotBlank(second)) {

            return first +
                    ", " +
                    second;
        }


        if (isNotBlank(first)) {

            return first;
        }


        return second;
    }


    // ====================================================
    // STRING VALIDATION
    // ====================================================

    private boolean isNotBlank(
            String value
    ) {

        return value != null &&
                !value.trim().isEmpty();
    }


    // ====================================================
    // RESULT
    // ====================================================

    private record GeocodeResult(
            double lat,
            double lon,
            String formattedAddress,
            double confidence
    ) {
    }
}
