package io.github.logeshlodi.apiframework.models;

import java.util.List;

/** A JSON-friendly API model that demonstrates nested-object mapping. */
public record UserProfile(String id, String name, Address address, List<String> roles) {

    public UserProfile {
        roles = roles == null ? List.of() : List.copyOf(roles);
    }
}
