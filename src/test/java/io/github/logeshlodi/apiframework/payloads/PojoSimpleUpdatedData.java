package io.github.logeshlodi.apiframework.payloads;

/** Test data for the "update friend" request (UpdateFriendTestCase, TC4). */
public final class PojoSimpleUpdatedData {

    private PojoSimpleUpdatedData() {
    }

    public static PojoBodyData getUpdatedBodyData() {
        PojoBodyData data = new PojoBodyData();
        data.setFirstName("Logesh");
        data.setLastName("Singh Bhatti");
        data.setAge(9);
        data.setProfession("IT");
        data.setId(999);
        return data;
    }
}
