package io.github.logeshlodi.apiframework.generated;

import static io.restassured.module.mockmvc.RestAssuredMockMvc.given;
import static org.hamcrest.Matchers.equalTo;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.springframework.test.web.servlet.MockMvc;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.payments.PaymentsApplication;

import io.github.logeshlodi.apiframework.generated.NegativeCaseGenerator.NegativeCase;
import io.qameta.allure.Allure;
import io.restassured.module.mockmvc.RestAssuredMockMvc;

/**
 * Module 13e: every case {@link NegativeCaseGenerator} derives from {@code payments-api.yaml}
 * must be refused with 400, before any business logic runs.
 *
 * <p>Add a rule to the spec (say {@code maximum: 100000000}) and a new test appears here with
 * no new code. The first run of this class found that the service accepted JSON numbers for
 * text fields and ignored unknown fields; strict JSON reading in {@code application.properties}
 * fixed both.
 */
@SpringBootTest(classes = PaymentsApplication.class)
@AutoConfigureMockMvc
public class GeneratedNegativeTest extends AbstractTestNGSpringContextTests {

    private static final List<NegativeCase> CASES =
            NegativeCaseGenerator.fromSpec("openapi/payments-api.yaml", "CreatePayment");

    @Autowired
    private MockMvc mockMvc;

    @BeforeClass
    public void useMockMvc() {
        RestAssuredMockMvc.mockMvc(mockMvc);
    }

    @DataProvider(name = "negativeCases")
    public Object[][] negativeCases() {
        return CASES.stream().map(negativeCase -> new Object[] {negativeCase}).toArray(Object[][]::new);
    }

    @Test(description = "The generator covers every rule in the schema")
    public void generatorProducesACaseForEveryRule() {
        // 4 required fields x (missing, null) + 4 type cases + minimum + minLength + 2 patterns + unknown field
        Assert.assertEquals(CASES.size(), 17, CASES.toString());
    }

    @Test(description = "The valid example from the spec is accepted, so the 400s below are caused by each mutation")
    public void theSpecExampleIsAccepted() {
        given().contentType("application/json").header("Idempotency-Key", UUID.randomUUID().toString())
                .body("{\"merchantId\":\"M-GEN\",\"amountMinor\":1500,\"currency\":\"INR\",\"cardNumber\":\"4111111111111111\"}")
        .when().post("/api/payments")
        .then().statusCode(201);
    }

    @Test(dataProvider = "negativeCases", description = "Each generated request that breaks the contract gets 400")
    public void contractViolationIsRejected(NegativeCase negativeCase) {
        Allure.parameter("rule", negativeCase.rule());
        Allure.attachment("Generated body", "application/json", negativeCase.body());

        given().contentType("application/json").header("Idempotency-Key", UUID.randomUUID().toString())
                .body(negativeCase.body())
        .when().post("/api/payments")
        .then().statusCode(400)
                .body("status", equalTo(400));
    }
}
