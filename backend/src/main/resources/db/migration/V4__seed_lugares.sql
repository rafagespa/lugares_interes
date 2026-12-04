INSERT INTO categorias (nombre)
VALUES ('Puntos de interés')
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO lugares (nombre, descripcion, latitud, longitud, categoria_id)
SELECT datos.nombre, datos.descripcion, datos.latitud, datos.longitud, c.id
FROM (
    VALUES
        ('Ayuntamiento de Paterna',
         'Casa consistorial de Paterna, en la plaza del Ingeniero Castells. Sede del gobierno municipal de la localidad valenciana.',
         39.500839, -0.439444),
        ('Ayuntamiento de Valencia',
         'Casa consistorial de Valencia, en la plaza del Ayuntamiento, presidida por su torre del reloj. Declarada Bien de Interés Cultural.',
         39.469796, -0.377053),
        ('Torre Eiffel',
         'Torre de hierro de 330 metros construida por Gustave Eiffel para la Exposición Universal de 1889. Símbolo de París.',
         48.858370, 2.294481),
        ('Golden Gate',
         'Puente colgante de color naranja internacional que cruza el estrecho homónimo y une San Francisco con el condado de Marin.',
         37.819929, -122.478255),
        ('Big Ben',
         'Torre del reloj del palacio de Westminster, en Londres. Uno de los edificios más reconocibles y fotografiados del Reino Unido.',
         51.500729, -0.124625)
) AS datos (nombre, descripcion, latitud, longitud)
CROSS JOIN categorias c
WHERE c.nombre = 'Puntos de interés'
  AND NOT EXISTS (SELECT 1 FROM lugares l WHERE l.nombre = datos.nombre);
