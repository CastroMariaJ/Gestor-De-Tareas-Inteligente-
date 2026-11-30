\set ON_ERROR_STOP on
\if :{?tareas_relaciones}
\else
    \set tareas_relaciones '[]'
\endif
\if :{?recordatorios_relaciones}
\else
    \set recordatorios_relaciones '[]'
\endif

BEGIN;
SET LOCAL search_path = public, pg_temp;
LOCK TABLE usuarios, categorias, tareas, recordatorios IN ACCESS EXCLUSIVE MODE;

ALTER TABLE tareas ADD COLUMN IF NOT EXISTS usuario_id bigint, ADD COLUMN IF NOT EXISTS categoria_id bigint;
ALTER TABLE recordatorios ADD COLUMN IF NOT EXISTS tarea_id bigint;

CREATE TEMP TABLE enlaces_tareas (
    tarea_id bigint PRIMARY KEY, usuario_id bigint NOT NULL, categoria_id bigint NOT NULL
) ON COMMIT DROP;
INSERT INTO enlaces_tareas
SELECT * FROM jsonb_to_recordset(:'tareas_relaciones'::jsonb)
    AS enlace(tarea_id bigint, usuario_id bigint, categoria_id bigint);

CREATE TEMP TABLE enlaces_recordatorios (
    recordatorio_id bigint PRIMARY KEY, tarea_id bigint NOT NULL
) ON COMMIT DROP;
INSERT INTO enlaces_recordatorios
SELECT * FROM jsonb_to_recordset(:'recordatorios_relaciones'::jsonb)
    AS enlace(recordatorio_id bigint, tarea_id bigint);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM enlaces_tareas e LEFT JOIN tareas t ON t.id = e.tarea_id
        WHERE t.id IS NULL OR (t.usuario_id IS NOT NULL AND t.usuario_id <> e.usuario_id)
            OR (t.categoria_id IS NOT NULL AND t.categoria_id <> e.categoria_id)
    ) OR EXISTS (
        SELECT 1 FROM enlaces_recordatorios e LEFT JOIN recordatorios r ON r.id = e.recordatorio_id
        WHERE r.id IS NULL OR (r.tarea_id IS NOT NULL AND r.tarea_id <> e.tarea_id)
    ) THEN
        RAISE EXCEPTION 'El mapa incluye una fila inexistente o intenta cambiar una relación ya asignada';
    END IF;
    IF EXISTS (SELECT 1 FROM usuarios WHERE length(telefono) > 20) THEN
        RAISE EXCEPTION 'Hay teléfonos con más de 20 caracteres. Revísalos antes de migrar';
    END IF;
END $$;

UPDATE tareas t
SET usuario_id = e.usuario_id, categoria_id = e.categoria_id
FROM enlaces_tareas e WHERE t.id = e.tarea_id AND (t.usuario_id IS NULL OR t.categoria_id IS NULL);
UPDATE recordatorios r
SET tarea_id = e.tarea_id FROM enlaces_recordatorios e WHERE r.id = e.recordatorio_id AND r.tarea_id IS NULL;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM tareas WHERE usuario_id IS NULL OR categoria_id IS NULL)
        OR EXISTS (SELECT 1 FROM recordatorios WHERE tarea_id IS NULL) THEN
        RAISE EXCEPTION 'Faltan asignaciones. Proporciona los mapas tareas_relaciones y recordatorios_relaciones';
    END IF;
END $$;

ALTER TABLE tareas DROP CONSTRAINT IF EXISTS tareas_prioridad_check;
UPDATE tareas SET prioridad = upper(prioridad) WHERE prioridad IN ('Baja', 'Media', 'Alta');
ALTER TABLE tareas
    ADD CONSTRAINT tareas_prioridad_check CHECK (prioridad IN ('BAJA', 'MEDIA', 'ALTA')),
    ALTER COLUMN usuario_id SET NOT NULL,
    ALTER COLUMN categoria_id SET NOT NULL,
    ALTER COLUMN descripcion TYPE varchar(500),
    ALTER COLUMN descripcion DROP NOT NULL;
ALTER TABLE recordatorios ALTER COLUMN tarea_id SET NOT NULL;
ALTER TABLE usuarios ALTER COLUMN telefono TYPE varchar(20);

DO $$
DECLARE
    clave record;
BEGIN
    FOR clave IN SELECT * FROM (VALUES
        ('tareas', 'usuario_id', 'usuarios', 'fk_tareas_usuario'),
        ('tareas', 'categoria_id', 'categorias', 'fk_tareas_categoria'),
        ('recordatorios', 'tarea_id', 'tareas', 'fk_recordatorios_tarea')
    ) AS claves(tabla, columna, destino, nombre)
    LOOP
        IF NOT EXISTS (
            SELECT 1 FROM pg_constraint c JOIN pg_attribute a ON a.attrelid = c.conrelid
            WHERE c.contype = 'f' AND c.conrelid = to_regclass(clave.tabla)
                AND c.confrelid = to_regclass(clave.destino) AND a.attname = clave.columna
                AND c.conkey = ARRAY[a.attnum]
                AND c.confkey = ARRAY[(SELECT attnum FROM pg_attribute
                    WHERE attrelid = c.confrelid AND attname = 'id')]
        ) THEN
            EXECUTE format('ALTER TABLE %I ADD CONSTRAINT %I FOREIGN KEY (%I) REFERENCES %I(id)',
                clave.tabla, clave.nombre, clave.columna, clave.destino);
        END IF;
    END LOOP;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_usuarios_email ON usuarios (email);
CREATE UNIQUE INDEX IF NOT EXISTS uk_categorias_nombre ON categorias (nombre);
COMMIT;
