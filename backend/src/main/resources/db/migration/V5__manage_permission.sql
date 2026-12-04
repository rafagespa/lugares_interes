INSERT INTO permisos (nombre)
VALUES ('manage')
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permisos p
WHERE r.nombre = 'edit lugares'
  AND p.nombre = 'manage'
ON CONFLICT (rol_id, permiso_id) DO NOTHING;
