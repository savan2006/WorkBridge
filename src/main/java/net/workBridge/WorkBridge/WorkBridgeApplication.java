//package net.workBridge.WorkBridge;
//
//import org.springframework.boot.SpringApplication;
//import org.springframework.boot.autoconfigure.SpringBootApplication;
//import org.springframework.context.annotation.Bean;
//import org.springframework.scheduling.annotation.EnableScheduling;
//import org.springframework.transaction.annotation.EnableTransactionManagement;
//import org.springframework.web.client.RestTemplate;
//
//@SpringBootApplication
//@EnableTransactionManagement
//@EnableScheduling
//public class WorkBridgeApplication {
//
//	public static void main(String[] args) {
//		SpringApplication.run(WorkBridgeApplication.class, args);
//	}
//
//	@Bean
//	public RestTemplate restTemplate() {
//		return new RestTemplate();
//	}
//}

package net.workBridge.WorkBridge;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
@EnableTransactionManagement
@EnableScheduling
public class WorkBridgeApplication {

	public static void main(String[] args) {

		/*
		 * Load .env before Spring Boot starts.
		 */
		loadDotEnvIfPresent();

		/*
		 * MongoDB
		 *
		 * IMPORTANT:
		 * Spring Boot 4 uses:
		 *
		 * spring.mongodb.uri
		 *
		 * NOT:
		 *
		 * spring.data.mongodb.uri
		 */
		String mongoUri = System.getenv("WORKBRIDGE_MONGO_URI");

		if (mongoUri == null || mongoUri.isBlank()) {
			mongoUri = System.getProperty("WORKBRIDGE_MONGO_URI");
		}

		if (mongoUri != null && !mongoUri.isBlank()) {

			System.setProperty(
					"spring.mongodb.uri",
					mongoUri
			);
		}

		String mongoDatabase = System.getenv("WORKBRIDGE_MONGO_DATABASE");

		if (mongoDatabase == null || mongoDatabase.isBlank()) {
			mongoDatabase = System.getProperty("WORKBRIDGE_MONGO_DATABASE");
		}

		if (mongoDatabase == null || mongoDatabase.isBlank()) {
			mongoDatabase = "WorkBridge";
		}

		System.setProperty(
				"spring.mongodb.database",
				mongoDatabase
		);

		/*
		 * Redis
		 */
		String redisUrl = System.getenv("REDIS_URL");

		if (redisUrl == null || redisUrl.isBlank()) {
			redisUrl = System.getProperty("REDIS_URL");
		}

		if (redisUrl != null && !redisUrl.isBlank()) {

			System.setProperty(
					"spring.data.redis.url",
					redisUrl
			);
		}

		/*
		 * Debug information.
		 *
		 * Do not print the actual URI because it contains
		 * username/password credentials.
		 */
		System.out.println(
				"WORKBRIDGE_MONGO_URI loaded: "
						+ (mongoUri != null && !mongoUri.isBlank())
		);

		System.out.println(
				"WORKBRIDGE_MONGO_URI is Atlas: "
						+ (mongoUri != null
						&& mongoUri.startsWith("mongodb+srv://"))
		);

		System.out.println(
				"spring.mongodb.uri configured: "
						+ (System.getProperty("spring.mongodb.uri") != null
						&& !System.getProperty("spring.mongodb.uri").isBlank())
		);

		System.out.println(
				"MongoDB database: " + mongoDatabase
		);

		SpringApplication.run(
				WorkBridgeApplication.class,
				args
		);
	}


	private static void loadDotEnvIfPresent() {

		Path envFile = findEnvFile();

		if (envFile == null) {

			System.out.println(
					"No .env file found."
			);

			return;
		}

		System.out.println(
				"Loading .env from: "
						+ envFile.toAbsolutePath()
		);

		Set<String> loadedKeys = new HashSet<>();

		try {

			for (String line : Files.readAllLines(envFile)) {

				String trimmed = line.trim();

				/*
				 * Ignore empty lines and comments.
				 */
				if (trimmed.isEmpty()
						|| trimmed.startsWith("#")
						|| !trimmed.contains("=")) {

					continue;
				}

				String[] parts = trimmed.split(
						"=",
						2
				);

				String key = parts[0].trim();
				String value = parts[1].trim();

				if (key.isEmpty()) {
					continue;
				}

				/*
				 * Keep real OS environment variables untouched.
				 */
				if (System.getenv(key) == null
						&& System.getProperty(key) == null) {

					System.setProperty(
							key,
							value
					);

					loadedKeys.add(key);
				}
			}

		} catch (IOException e) {

			System.err.println(
					"Could not read .env file: "
							+ envFile
							+ " -> "
							+ e.getMessage()
			);
		}

		if (!loadedKeys.isEmpty()) {

			System.out.println(
					"Loaded "
							+ loadedKeys.size()
							+ " values from .env."
			);
		}
	}


	private static Path findEnvFile() {

		/*
		 * First check IntelliJ's working directory.
		 */
		Path cwdCandidate = Paths.get(
				System.getProperty("user.dir"),
				".env"
		);

		if (Files.exists(cwdCandidate)) {
			return cwdCandidate;
		}

		/*
		 * Then try to locate the project root from
		 * the compiled class location.
		 */
		try {

			Path codeLocation = Paths.get(
					WorkBridgeApplication.class
							.getProtectionDomain()
							.getCodeSource()
							.getLocation()
							.toURI()
			);

			Path dir = Files.isDirectory(codeLocation)
					? codeLocation
					: codeLocation.getParent();

			while (dir != null) {

				/*
				 * Project root normally contains pom.xml.
				 */
				if (Files.exists(
						dir.resolve("pom.xml")
				)) {

					Path candidate =
							dir.resolve(".env");

					if (Files.exists(candidate)) {
						return candidate;
					}

					return null;
				}

				dir = dir.getParent();
			}

		} catch (
				URISyntaxException
				| NullPointerException e
		) {

			System.err.println(
					"Could not locate project root: "
							+ e.getMessage()
			);
		}

		return null;
	}


	@Bean
	public RestTemplate restTemplate() {
		return new RestTemplate();
	}
}