CREATE TABLE IF NOT EXISTS application_registration (
                                                        application_id TEXT PRIMARY KEY NOT NULL,
                                                        display_name TEXT NOT NULL,
                                                        application_version TEXT NOT NULL,
                                                        required_platform_contract_version TEXT NOT NULL,
                                                        status TEXT NOT NULL,

                                                        CONSTRAINT chk_application_registration_status
                                                        CHECK (status IN ('REGISTERED', 'ENABLED', 'DISABLED', 'REVOKED')),

    CONSTRAINT chk_application_id_not_empty
    CHECK (length(trim(application_id)) > 0),

    CONSTRAINT chk_display_name_not_empty
    CHECK (length(trim(display_name)) > 0)
    );

CREATE INDEX IF NOT EXISTS idx_application_registration_status
    ON application_registration(status);
