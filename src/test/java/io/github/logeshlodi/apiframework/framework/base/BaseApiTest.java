package Org.Testing.Framework.base;

import java.io.IOException;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Listeners;

import Org.Testing.Framework.auth.AuthStrategy;
import Org.Testing.Framework.auth.AuthStrategyFactory;
import Org.Testing.Framework.config.ConfigManager;
import Org.Testing.Framework.config.Environment;
import Org.Testing.Framework.listeners.ApiTestListener;
import Org.Testing.Framework.spec.SpecFactory;
import Org.Testing.Support.LearningApiFixture;
import io.restassured.specification.RequestSpecification;

/**
 * <b>Template Method</b>: {@link #setUpFramework()} fixes the order of the set-up steps
 * (load config, find the base URL, choose auth, build the spec) and is {@code final},
 * so no test can break that order. Subclasses customise individual steps by overriding
 * the "hook" methods ({@link #createConfig()}, {@link #authStrategy(String)}, {@link #afterSetUp()}).
 *
 * <p>When not to use inheritance: deep base-class hierarchies get hard to follow.
 * Keep one thin base class; put reusable behaviour in clients and utilities (composition).
 */
@Listeners(ApiTestListener.class)
public abstract class BaseApiTest {

    protected ConfigManager config;
    protected String baseUrl;
    protected RequestSpecification spec;

    private final LearningApiFixture localApi = new LearningApiFixture();

    @BeforeClass(alwaysRun = true)
    public final void setUpFramework() throws IOException {
        config = createConfig();
        baseUrl = resolveBaseUrl();
        spec = SpecFactory.requestSpec(baseUrl, authStrategy(baseUrl));
        afterSetUp();
    }

    @AfterClass(alwaysRun = true)
    public final void tearDownFramework() {
        localApi.close();
    }

    /** Hook: which configuration to use. Default: the shared Singleton (-Denv / ENV). */
    protected ConfigManager createConfig() {
        return ConfigManager.getInstance();
    }

    /** Hook: how to authenticate. Default: whatever auth.type says. */
    protected AuthStrategy authStrategy(String baseUrl) {
        return AuthStrategyFactory.fromConfig(config, baseUrl);
    }

    /** Hook: extra set-up such as creating API clients. Default: nothing. */
    protected void afterSetUp() {
    }

    private String resolveBaseUrl() throws IOException {
        if (config.environment() == Environment.LOCAL && config.find("base.url").isEmpty()) {
            localApi.start();
            return localApi.baseUrl();
        }
        return config.get("base.url");
    }
}
