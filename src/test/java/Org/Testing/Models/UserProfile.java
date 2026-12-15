package Org.Testing.Models;

import java.util.List;

/** A JSON-friendly API model that demonstrates nested-object mapping. */
public record UserProfile(String id, String name, Address address, List<String> roles) {
}
