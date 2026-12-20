UPDATE users SET email = lower(trim(email)) WHERE email <> lower(trim(email));

DROP INDEX uk_users_tenant_email;

CREATE UNIQUE INDEX uk_users_email ON users (lower(email));
