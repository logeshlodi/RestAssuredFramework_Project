package io.github.logeshlodi.apiframework.protocols;

import static io.restassured.RestAssured.given;
import static io.restassured.matcher.RestAssuredMatchers.matchesXsdInClasspath;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.hasXPath;
import static org.hamcrest.Matchers.not;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.config.RestAssuredConfig;
import io.restassured.config.XmlConfig;
import io.restassured.path.xml.XmlPath;

/**
 * Live twin of {@link SoapAndXmlTest}: a real SOAP 1.1 service (W3Schools' public TempConvert,
 * an ASP.NET .asmx service) and XSD validation of httpbin.org's XML sample.
 *
 * <p>Added December 2026. Two other well-known public SOAP demos were tried first and dropped:
 * dataaccess.com's NumberConversion resets connections from GitHub's runners, and
 * dneonline.com's calculator turns away the JDK HTTP client that Rest Assured 7 uses.
 * Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class SoapAndXmlLiveTest {

    private static final String TEMP_NS = "https://www.w3schools.com/xml/";
    private static final String C_TO_F_ACTION = "\"https://www.w3schools.com/xml/CelsiusToFahrenheit\"";
    private static final String PATH = "/xml/tempconvert.asmx";

    private static String celsiusToFahrenheit(String celsius) {
        return """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body>
                    <CelsiusToFahrenheit xmlns="https://www.w3schools.com/xml/"><Celsius>{c}</Celsius></CelsiusToFahrenheit>
                  </soap:Body>
                </soap:Envelope>""".replace("{c}", celsius);
    }

    @Test(groups = "live", description = "SOAP request; read the response with GPath (prefixes ignored)")
    public void soapCallWithGPath() {
        XmlPath xml = given().baseUri(PublicApis.SOAP_TEMPCONVERT)
                .contentType("text/xml; charset=UTF-8")
                .header("SOAPAction", C_TO_F_ACTION)
                .body(celsiusToFahrenheit("100"))
        .when()
                .post(PATH)
        .then()
                .statusCode(200)
                .extract().xmlPath();

        org.testng.Assert.assertEquals(xml.getString("Envelope.Body.CelsiusToFahrenheitResponse.CelsiusToFahrenheitResult"), "212");
    }

    @Test(groups = "live", description = "Namespace-exact XPath with declared namespaces")
    public void soapCallWithNamespacedXPath() {
        given().baseUri(PublicApis.SOAP_TEMPCONVERT)
                .config(RestAssuredConfig.config().xmlConfig(XmlConfig.xmlConfig().namespaceAware(true)))
                .contentType("text/xml; charset=UTF-8")
                .header("SOAPAction", C_TO_F_ACTION)
                .body(celsiusToFahrenheit("0"))
        .when()
                .post(PATH)
        .then()
                .statusCode(200)
                .body(hasXPath("//*[local-name()='CelsiusToFahrenheitResponse' and namespace-uri()='" + TEMP_NS + "']"
                        + "/*[local-name()='CelsiusToFahrenheitResult']", org.hamcrest.Matchers.equalTo("32")));
    }

    @Test(groups = "live", description = "SOAP faults usually come with HTTP 500; assert on faultcode and faultstring")
    public void soapFault() {
        // An operation the service does not have, and no SOAPAction: the service answers with a fault.
        given().baseUri(PublicApis.SOAP_TEMPCONVERT)
                .contentType("text/xml; charset=UTF-8")
                .body("""
                        <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                          <soap:Body><NoSuchOperation xmlns="https://www.w3schools.com/xml/"/></soap:Body>
                        </soap:Envelope>""")
        .when()
                .post(PATH)
        .then()
                .statusCode(500)
                .body("Envelope.Body.Fault.faultcode", not(emptyOrNullString()))
                .body("Envelope.Body.Fault.faultstring", not(emptyOrNullString()));
    }

    @Test(groups = "live", description = "XSD validation of an XML response (the XML equivalent of JSON Schema)")
    public void xmlMatchesXsd() {
        given().baseUri(PublicApis.HTTPBIN)
        .when()
                .get("/xml")
        .then()
                .statusCode(200)
                .body(matchesXsdInClasspath("xsd/live/slideshow.xsd"));
    }
}
