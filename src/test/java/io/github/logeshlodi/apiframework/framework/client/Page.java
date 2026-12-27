package io.github.logeshlodi.apiframework.framework.client;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** A generic page of results: {"page":1,"total":3,"data":[...]}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Page<T>(int page, int total, List<T> data) {

    /** Defensive copy: callers cannot change the page's list after it is built (SpotBugs EI_EXPOSE_REP). */
    public Page {
        data = data == null ? List.of() : List.copyOf(data);
    }
}
