package Org.Testing.Framework.client;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** A generic page of results: {"page":1,"total":3,"data":[...]}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Page<T>(int page, int total, List<T> data) {
}
