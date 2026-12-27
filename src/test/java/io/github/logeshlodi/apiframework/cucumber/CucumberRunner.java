package io.github.logeshlodi.apiframework.cucumber;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

/**
 * Entry point that lets Maven Surefire (and IDEs) run every .feature file under
 * src/test/resources/features on the JUnit Platform.
 *
 * <p>Report plugins and other options live in src/test/resources/junit-platform.properties.
 * Run one tag from the command line: {@code mvn test -Dcucumber.filter.tags="@smoke"}.
 */
@Suite(failIfNoTests = false)
@IncludeEngines("cucumber")
@SelectPackages("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "io.github.logeshlodi.apiframework.cucumber")
public class CucumberRunner {
}
