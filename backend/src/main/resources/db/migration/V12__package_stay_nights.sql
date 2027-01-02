-- NULL keeps legacy offers out of the overnight catalogue until explicitly configured.
ALTER TABLE package_offer ADD COLUMN stay_nights integer,
    ADD CONSTRAINT ck_package_stay_nights CHECK (stay_nights > 0);
