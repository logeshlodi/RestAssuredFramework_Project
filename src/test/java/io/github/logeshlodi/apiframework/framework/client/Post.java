package io.github.logeshlodi.apiframework.framework.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** A JSONPlaceholder post, as returned by /posts (used by the live API-client example). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Post(Integer userId, Integer id, String title, String body) {
}
