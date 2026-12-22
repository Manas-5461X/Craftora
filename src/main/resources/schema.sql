CREATE UNIQUE INDEX IF NOT EXISTS seller_profiles_email_upper_uq
    ON seller_profiles (upper(email));
