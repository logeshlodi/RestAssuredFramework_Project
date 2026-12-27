package io.github.logeshlodi.apiframework.payloads;

/**
 * A classic POJO (Plain Old Java Object) request body with getters and setters.
 *
 * <p>Fields use lowerCamelCase so that every JSON mapper (Jackson, Gson) produces
 * the same keys: {@code firstName}, {@code lastName} and so on. The original
 * version used {@code FirstName}, which Gson serialised as "FirstName" and the API
 * did not recognise.
 *
 * <p>Modern alternatives: a Java {@code record} (see {@code io.github.logeshlodi.apiframework.models}) for
 * immutable data, or Lombok's {@code @Data}/{@code @Builder} to remove boilerplate.
 */
public class PojoBodyData {

    private String firstName;
    private String lastName;
    private int age;
    private String profession;
    private int id;

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getProfession() {
        return profession;
    }

    public void setProfession(String profession) {
        this.profession = profession;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }
}
