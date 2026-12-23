package com.techfirm.foundry.platform.contracts.version;

import java.util.regex.Pattern;

/**
 * A semantic version value used by platform contracts.
 *
 * <p>Versions follow the MAJOR.MINOR.PATCH format and support
 * optional prerelease and build metadata.
 *
 * @param value canonical semantic version
 */
public record ApplicationVersion(String value) {

    private static final Pattern VALID_VERSION = Pattern.compile(
        "^(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)"
            + "(?:-([0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*))?"
            + "(?:\\+([0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*))?$"
    );

    public ApplicationVersion {
        if (value == null || !VALID_VERSION.matcher(value).matches()) {
            throw new IllegalArgumentException(
                "Version must follow semantic versioning: MAJOR.MINOR.PATCH."
            );
        }

        validatePrereleaseIdentifiers(value);
    }

    /**
     * Creates a validated semantic version.
     *
     * @param value semantic version string
     * @return validated version
     */
    public static ApplicationVersion of(String value) {
        return new ApplicationVersion(value);
    }

    private static void validatePrereleaseIdentifiers(String version) {
        int prereleaseStart = version.indexOf('-');
        if (prereleaseStart < 0) {
            return;
        }

        int buildStart = version.indexOf('+', prereleaseStart);
        String prerelease = buildStart >= 0
            ? version.substring(prereleaseStart + 1, buildStart)
            : version.substring(prereleaseStart + 1);

        for (String identifier : prerelease.split("\\.")) {
            if (identifier.matches("\\d+") && identifier.length() > 1
                && identifier.startsWith("0")) {
                throw new IllegalArgumentException(
                    "Numeric prerelease identifiers must not contain leading zeroes."
                );
            }
        }
    }
}
