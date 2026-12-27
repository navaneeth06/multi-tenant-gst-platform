-- Users sign in with their email, which is unique across all tenants.
DROP INDEX uk_users_tenant_username;

ALTER TABLE users DROP COLUMN username;
