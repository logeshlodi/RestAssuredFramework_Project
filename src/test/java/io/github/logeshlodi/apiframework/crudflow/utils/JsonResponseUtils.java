package io.github.logeshlodi.apiframework.crudflow.utils;

import io.restassured.response.Response;

/** Reads a single value from a JSON response using a Rest Assured (GPath) JSON path. */
public final class JsonResponseUtils {

    private JsonResponseUtils() {
    }

    /**
     * {@code getString} returns {@code null} for a missing path instead of throwing a
     * NullPointerException, which the original {@code get(path).toString()} did.
     */
    public static String readValue(Response response, String jsonPath) {
        return response.jsonPath().getString(jsonPath);
    }
}
