package io.github.logeshlodi.apiframework.payloads;

/**
 * Builder pattern for test data: readable, sets sensible defaults, and lets each
 * test override only the fields it cares about.
 *
 * <pre>{@code
 * PojoBodyData teenager = FriendBuilder.aFriend().withAge(15).build();
 * }</pre>
 *
 * Lombok's {@code @Builder} generates the same thing; writing it once by hand shows how it works.
 */
public final class FriendBuilder {

    private String firstName = "Arshbir";
    private String lastName = "Singh";
    private int age = 9;
    private String profession = "Student";
    private int id = 999;

    private FriendBuilder() {
    }

    public static FriendBuilder aFriend() {
        return new FriendBuilder();
    }

    public FriendBuilder withFirstName(String firstName) {
        this.firstName = firstName;
        return this;
    }

    public FriendBuilder withLastName(String lastName) {
        this.lastName = lastName;
        return this;
    }

    public FriendBuilder withAge(int age) {
        this.age = age;
        return this;
    }

    public FriendBuilder withProfession(String profession) {
        this.profession = profession;
        return this;
    }

    public FriendBuilder withId(int id) {
        this.id = id;
        return this;
    }

    public PojoBodyData build() {
        PojoBodyData data = new PojoBodyData();
        data.setFirstName(firstName);
        data.setLastName(lastName);
        data.setAge(age);
        data.setProfession(profession);
        data.setId(id);
        return data;
    }
}
