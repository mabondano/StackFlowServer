-- F4.2: the passwords of external databases are stored encrypted (SecretCipher, AES-GCM): "v1:" and Base64 of
-- nonce, ciphertext and tag. A password of 255 characters needs up to 380 characters, so the column grows.
ALTER TABLE db_connections MODIFY password_encrypted VARCHAR(512) NULL;
