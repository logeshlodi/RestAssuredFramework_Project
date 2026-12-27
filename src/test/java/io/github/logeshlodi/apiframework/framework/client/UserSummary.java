package io.github.logeshlodi.apiframework.framework.client;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** One entry of the GET /users list. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserSummary(int id, String name, int age, boolean active, List<String> roles) {

    public UserSummary {
        roles = roles == null ? List.of() : List.copyOf(roles);
    }
}
