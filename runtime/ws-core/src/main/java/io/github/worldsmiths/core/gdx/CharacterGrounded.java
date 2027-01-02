package io.github.worldsmiths.core.gdx;

/**
 * Feet-on-support contract for character {@code grounded}. Package-visible so unit tests can prove
 * airborne wall contact is not grounded without constructing a real Box2D {@code World}.
 */
final class CharacterGrounded {

    private CharacterGrounded() {}

    /**
     * True when the character is resting on {@code other}: horizontal overlap, other center below,
     * feet within 0.05 of the other top, {@code vy <= 0.05}, and the other is not a sensor.
     */
    static boolean feetOnSupport(
            float characterX,
            float characterY,
            float characterHalfW,
            float characterHalfH,
            float characterVy,
            float otherX,
            float otherY,
            float otherHalfW,
            float otherHalfH,
            boolean otherSensor) {
        if (otherSensor) {
            return false;
        }
        float slop = 0.05f;
        boolean horizontal = Math.abs(otherX - characterX) < characterHalfW + otherHalfW;
        float characterBottom = characterY - characterHalfH;
        float otherTop = otherY + otherHalfH;
        return horizontal
                && otherY < characterY
                && Math.abs(characterBottom - otherTop) <= slop
                && characterVy <= 0.05f;
    }
}
