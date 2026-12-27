package Org.Testing.Protocols;

import static io.restassured.RestAssured.given;
import static io.restassured.matcher.RestAssuredMatchers.matchesXsdInClasspath;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.hasXPath;
import static org.hamcrest.Matchers.not;

import java.net.http.HttpClient;

import org.testng.annotations.Test;

import Org.Testing.Live.PublicApis;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.config.XmlConfig;
import io.restassured.path.xml.XmlPath;

/**
 * Live twin of {@link SoapAndXmlTest}: a real SOAP 1.1 service (the public dneonline.com
 * calculator, an ASP.NET .asmx service) and XSD validation of httpbin.org's XML sample.
 *
 * <p>Added December 2026. The calculator is served over plain HTTP only; that is fine for a
 * public demo with no data, never for real traffic. Run with {@code ./mvnw verify -Plive}.
 *
 * <p>Real-world quirk: on plain HTTP the JDK client that Rest Assured 7 uses asks the server to
 * upgrade to HTTP/2 ({@code Upgrade: h2c}). This older IIS server closes the connection instead
 * of answering, so the SOAP calls pin the client to HTTP/1.1 with {@code customizeClient}.
 */
@Test(groups = "live")
public class SoapAndXmlLiveTest {

    private static final String CALC_NS = "http://tempuri.org/";
    private static final String ADD_ACTION = "\"http://tempuri.org/Add\"";

    /** HTTP/1.1 only: see the class comment. */
    private static final RestAssuredConfig HTTP_1_1 = RestAssuredConfig.config().httpClient(HttpClientConfig.httpClientConfig()
            .customizeClient(HttpClient.Builder.class, builder -> builder.version(HttpClient.Version.HTTP_1_1)));

    private static String addRequest(String a, String b) {
        return """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body>
                    <Add xmlns="http://tempuri.org/"><intA>{a}</intA><intB>{b}</intB></Add>
                  </soap:Body>
                </soap:Envelope>""".replace("{a}", a).replace("{b}", b);
    }

    @Test(groups = "live", description = "SOAP request; read the response with GPath (prefixes ignored)")
    public void soapCallWithGPath() {
        XmlPath xml = given().baseUri(PublicApis.SOAP_CALCULATOR).config(HTTP_1_1)
                .contentType("text/xml; charset=UTF-8")
                .header("SOAPAction", ADD_ACTION)
                .body(addRequest("2", "3"))
        .when()
                .post("/calculator.asmx")
        .then()
                .statusCode(200)
                .extract().xmlPath();

        org.testng.Assert.assertEquals(xml.getString("Envelope.Body.AddResponse.AddResult"), "5");
    }

    @Test(groups = "live", description = "Namespace-exact XPath with declared namespaces")
    public void soapCallWithNamespacedXPath() {
        given().baseUri(PublicApis.SOAP_CALCULATOR)
                .config(HTTP_1_1.xmlConfig(XmlConfig.xmlConfig().namespaceAware(true)))
                .contentType("text/xml; charset=UTF-8")
                .header("SOAPAction", ADD_ACTION)
                .body(addRequest("40", "2"))
        .when()
                .post("/calculator.asmx")
        .then()
                .statusCode(200)
                .body(hasXPath("//*[local-name()='AddResponse' and namespace-uri()='" + CALC_NS + "']/*[local-name()='AddResult']",
                        org.hamcrest.Matchers.equalTo("42")));
    }

    @Test(groups = "live", description = "SOAP faults usually come with HTTP 500; assert on faultcode and faultstring")
    public void soapFault() {
        // "abc" is not an int, so the service cannot read the request and answers with a Client fault.
        given().baseUri(PublicApis.SOAP_CALCULATOR).config(HTTP_1_1)
                .contentType("text/xml; charset=UTF-8")
                .header("SOAPAction", ADD_ACTION)
                .body(addRequest("abc", "3"))
        .when()
                .post("/calculator.asmx")
        .then()
                .statusCode(500)
                .body("Envelope.Body.Fault.faultcode", containsString("Client"))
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
