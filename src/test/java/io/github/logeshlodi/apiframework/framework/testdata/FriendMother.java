package io.github.logeshlodi.apiframework.framework.testdata;

import io.github.logeshlodi.apiframework.payloads.FriendBuilder;
import io.github.logeshlodi.apiframework.payloads.PojoBodyData;

/**
 * <b>Object Mother</b>: named, ready-made test objects for the cases tests keep needing.
 *
 * <p>Builder vs Object Mother: the {@link FriendBuilder} is flexible (set any field);
 * the Mother gives the common cases a name, so a test says {@code FriendMother.student()}
 * instead of repeating the same five builder calls. Mothers usually use builders inside.
 */
public final class FriendMother {

    private FriendMother() {
    }

    /** The original course friend. */
    public static PojoBodyData student() {
        return FriendBuilder.aFriend().build();
    }

    /** The data UpdateFriendTestCase (TC4) sends with PUT. */
    public static PojoBodyData updatedProfessional() {
        return FriendBuilder.aFriend().withFirstName("Logesh").withLastName("Singh Bhatti").withProfession("IT").build();
    }

    /** Invalid: no first name, for negative tests. */
    public static PojoBodyData withoutFirstName() {
        return FriendBuilder.aFriend().withFirstName(null).build();
    }
}
