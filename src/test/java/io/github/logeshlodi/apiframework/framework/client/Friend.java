package io.github.logeshlodi.apiframework.framework.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Typed response model. {@code ignoreUnknown = true} lets the API add new fields
 * without breaking every test that reads this model (tolerant reader).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Friend(String id, String firstName, String lastName, String profession) {
}
