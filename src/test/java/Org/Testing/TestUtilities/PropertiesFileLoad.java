package Org.Testing.TestUtilities;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class PropertiesFileLoad {

	public static Properties PropFileLoad() throws IOException {
		return PropFileLoad("Env.properties");
	}

	public static Properties PropFileLoad(String path) throws IOException
	{
		Properties pr = new Properties();
		Path requestedPath = Path.of(path);
		Path configPath = Files.isRegularFile(requestedPath) ? requestedPath : Path.of("Env.properties");

		try (InputStream inputStream = Files.newInputStream(configPath)) {
			pr.load(inputStream);
		}

		String configuredBaseUrl = System.getProperty("api.base.url", pr.getProperty("API_BASE_URL", "http://localhost:3000"));
		String baseUrl = configuredBaseUrl.replaceAll("/+$", "");
		pr.setProperty("QA_URI1", baseUrl + "/friends");

		return pr;
	}

}
