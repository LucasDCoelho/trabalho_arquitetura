-- Conta criada pelo Google não tem senha e é identificada pelo "sub" do ID token.
alter table usuarios alter column senha_hash drop not null;
alter table usuarios add column google_sub varchar(255);
alter table usuarios add constraint uk_usuarios_google_sub unique (google_sub);
