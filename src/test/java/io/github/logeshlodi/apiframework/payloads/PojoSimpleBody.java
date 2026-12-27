package io.github.logeshlodi.apiframework.payloads;

/** Test data for the "create friend" request (CreateFriendTestCase, TC2). */
public final class PojoSimpleBody {

    private PojoSimpleBody() {
    }

    public static PojoBodyData getBodyData() {
        PojoBodyData data = new PojoBodyData();
        data.setFirstName("Arshbir");
        data.setLastName("Singh");
        data.setAge(9);
        data.setProfession("Student");
        data.setId(999);
        return data;
    }
}
