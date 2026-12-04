ALTER TABLE usuarios ADD COLUMN password_hash VARCHAR(100);

INSERT INTO usuarios (nombre, password_hash)
VALUES ('admin', '$2b$10$F1aGVSTkGRZDgTD6lWbPReqFkN4wDBU51zlJXod2Cc9gLzt7kPO86');

INSERT INTO usuario_roles (usuario_id, rol_id)
SELECT u.id, r.id
FROM usuarios u
JOIN roles r ON r.nombre = 'edit lugares'
WHERE u.nombre = 'admin';
