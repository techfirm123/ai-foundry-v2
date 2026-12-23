
package com.techfirm.foundry.platform.contracts.identity;

import java.util.regex.Pattern;

/**
 * Identifies an application integrated with the Foundry platform.
 *
 * <p>An application ID is a stable, lowercase identifier using a
 * hyphen-separated format. Examples include {@code agentverse}
 * and {@code foundry-studio}.
 *
 * <p>This type validates identifier syntax only. It does not
 * authenticate an application or establish authorization.
 * Trusted application identity must be resolved by the runtime
 * from an authenticated context.
 *
 * @param value the canonical application identifier
 */
public record ApplicationId(String value) {

    private static final Pattern VALID_APPLICATION_ID =
        Pattern.compile("^[a-z][a-z0-9]*(?:-[a-z0-9]+)*$");

    private static final int MIN_LENGTH = 2;

    private static final int MAX_LENGTH = 64;

    public ApplicationId {
        if (value == null
            || value.length() < MIN_LENGTH
            || value.length() > MAX_LENGTH
            || !VALID_APPLICATION_ID.matcher(value).matches()) {
            throw new IllegalArgumentException(
                "Application ID must be 2-64 lowercase characters "
                    + "using letters, numbers, and single hyphen separators."
            );
        }
    }

    /**
     * Creates an application ID from its canonical string value.
     *
     * @param value canonical application identifier
     * @return validated application ID
     */
    public static ApplicationId of(String value) {
        return new ApplicationId(value);
    }
}
