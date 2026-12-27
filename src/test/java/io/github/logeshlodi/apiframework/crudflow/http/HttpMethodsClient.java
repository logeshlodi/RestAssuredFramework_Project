package io.github.logeshlodi.apiframework.crudflow.http;

import static io.restassured.RestAssured.given;

import java.util.Properties;

import io.github.logeshlodi.apiframework.payloads.PojoBodyData;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.ObjectMapperConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/**
 * One method per HTTP verb, wrapping Rest Assured for the original CRUD flow.
 *
 * <p>The URI key (for example {@code QA_URI1}) is looked up in {@code env.properties},
 * so tests never hard-code environment URLs.
 *
 * <p>The request specification is built once (DRY) and carries:
 * <ul>
 *   <li>Gson as the object mapper, set per request rather than globally through
 *       {@code RestAssured.config}, so it cannot leak into other test classes;</li>
 *   <li>request/response logging only when a validation fails, which keeps passing
 *       runs quiet and failing runs easy to debug.</li>
 * </ul>
 */
public class HttpMethodsClient {

    private final Properties properties;
    private final RequestSpecification baseSpec;

    public HttpMethodsClient(Properties properties) {
        this.properties = properties;
        this.baseSpec = new RequestSpecBuilder()
                .setConfig(RestAssuredConfig.config().objectMapperConfig(
                        ObjectMapperConfig.objectMapperConfig().defaultObjectMapperType(ObjectMapperType.GSON)))
                .setAccept(ContentType.JSON)
                .build()
                .log().ifValidationFails();
    }

    public Response getRequest(String id, String uriKey) {
        return given().spec(baseSpec)
                .pathParam("id", id)
        .when()
                .get(uri(uriKey) + "/{id}");
    }

    public Response postRequest(PojoBodyData body, String uriKey) {
        return given().spec(baseSpec)
                .contentType(ContentType.JSON)
                .body(body)
        .when()
                .post(uri(uriKey));
    }

    public Response putRequest(PojoBodyData body, String uriKey, String id) {
        return given().spec(baseSpec)
                .contentType(ContentType.JSON)
                .pathParam("id", id)
                .body(body)
        .when()
                .put(uri(uriKey) + "/{id}");
    }

    public Response deleteRequest(String id, String uriKey) {
        return given().spec(baseSpec)
                .pathParam("id", id)
        .when()
                .delete(uri(uriKey) + "/{id}");
    }

    private String uri(String uriKey) {
        String uri = properties.getProperty(uriKey);
        if (uri == null) {
            throw new IllegalArgumentException("No URI configured for key " + uriKey + " in env.properties");
        }
        return uri;
    }
}
