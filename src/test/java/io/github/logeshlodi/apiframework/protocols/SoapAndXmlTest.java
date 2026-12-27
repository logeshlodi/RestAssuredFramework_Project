package io.github.logeshlodi.apiframework.protocols;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static io.restassured.RestAssured.given;
import static io.restassured.matcher.RestAssuredMatchers.matchesXsdInClasspath;
import static org.hamcrest.Matchers.hasXPath;

import java.io.IOException;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;

import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.restassured.config.RestAssuredConfig;
import io.restassured.config.XmlConfig;
import io.restassured.path.xml.XmlPath;

/**
 * Module 11g: SOAP and XML, still common in banking and card systems.
 *
 * <ul>
 *   <li>SOAP 1.1 = an XML envelope POSTed with {@code Content-Type: text/xml} and a {@code SOAPAction} header.</li>
 *   <li>Rest Assured GPath reads XML by element name, ignoring namespace prefixes.</li>
 *   <li>For namespace-exact checks, use XPath with {@code namespace-uri()}.</li>
 *   <li>XSD validation is the XML equivalent of JSON Schema.</li>
 * </ul>
 */
public class SoapAndXmlTest {

    private static final String ACC_NS = "http://example.test/accounts";
    private static final String REQUEST = """
            <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:acc="http://example.test/accounts">
              <soapenv:Body>
                <acc:GetBalanceRequest><acc:AccountId>ACC-1</acc:AccountId></acc:GetBalanceRequest>
              </soapenv:Body>
            </soapenv:Envelope>""";
    private static final String RESPONSE = """
            <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:acc="http://example.test/accounts">
              <soapenv:Body>
                <acc:GetBalanceResponse>
                  <acc:AccountId>ACC-1</acc:AccountId>
                  <acc:Balance currency="INR">2500.75</acc:Balance>
                </acc:GetBalanceResponse>
              </soapenv:Body>
            </soapenv:Envelope>""";
    private static final String FAULT = """
            <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
              <soapenv:Body>
                <soapenv:Fault><faultcode>soapenv:Client</faultcode><faultstring>Unknown account</faultstring></soapenv:Fault>
              </soapenv:Body>
            </soapenv:Envelope>""";

    private WireMockServer wireMock;
    private final LearningApiFixture api = new LearningApiFixture();

    @BeforeClass
    public void start() throws IOException {
        api.start();
        wireMock = new WireMockServer(options().dynamicPort());
        wireMock.start();
        wireMock.stubFor(WireMock.post(urlEqualTo("/soap/accounts"))
                .withHeader("SOAPAction", equalTo("\"GetBalance\""))
                .withRequestBody(containing("<acc:AccountId>ACC-1</acc:AccountId>"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "text/xml; charset=UTF-8").withBody(RESPONSE)));
        wireMock.stubFor(WireMock.post(urlEqualTo("/soap/accounts"))
                .withRequestBody(containing("<acc:AccountId>NOPE</acc:AccountId>"))
                .willReturn(aResponse().withStatus(500).withHeader("Content-Type", "text/xml; charset=UTF-8").withBody(FAULT)));
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        wireMock.stop();
        api.close();
    }

    @Test(description = "SOAP request; read the response with GPath (prefixes ignored)")
    public void soapCallWithGPath() {
        XmlPath xml = given().baseUri(wireMock.baseUrl())
                .contentType("text/xml; charset=UTF-8")
                .header("SOAPAction", "\"GetBalance\"")
                .body(REQUEST)
        .when()
                .post("/soap/accounts")
        .then()
                .statusCode(200)
                .extract().xmlPath();

        org.testng.Assert.assertEquals(xml.getString("Envelope.Body.GetBalanceResponse.Balance"), "2500.75");
        org.testng.Assert.assertEquals(xml.getString("Envelope.Body.GetBalanceResponse.Balance.@currency"), "INR");
    }

    @Test(description = "Namespace-exact XPath with declared namespaces")
    public void soapCallWithNamespacedXPath() {
        given().baseUri(wireMock.baseUrl())
                .config(RestAssuredConfig.config().xmlConfig(XmlConfig.xmlConfig().namespaceAware(true)))
                .contentType("text/xml; charset=UTF-8")
                .header("SOAPAction", "\"GetBalance\"")
                .body(REQUEST)
        .when()
                .post("/soap/accounts")
        .then()
                .statusCode(200)
                .body(hasXPath("//*[local-name()='GetBalanceResponse' and namespace-uri()='" + ACC_NS + "']/*[local-name()='Balance']",
                        org.hamcrest.Matchers.equalTo("2500.75")));
    }

    @Test(description = "SOAP faults usually come with HTTP 500; assert on faultcode and faultstring")
    public void soapFault() {
        given().baseUri(wireMock.baseUrl())
                .contentType("text/xml; charset=UTF-8")
                .header("SOAPAction", "\"GetBalance\"")
                .body(REQUEST.replace("ACC-1", "NOPE"))
        .when()
                .post("/soap/accounts")
        .then()
                .statusCode(500)
                .body("Envelope.Body.Fault.faultstring", org.hamcrest.Matchers.equalTo("Unknown account"));
    }

    @Test(description = "XSD validation of an XML response (the XML equivalent of JSON Schema)")
    public void xmlMatchesXsd() {
        given().baseUri(api.baseUrl())
        .when()
                .get("/xml/users/42")
        .then()
                .statusCode(200)
                .body(matchesXsdInClasspath("xsd/user.xsd"));
    }
}
