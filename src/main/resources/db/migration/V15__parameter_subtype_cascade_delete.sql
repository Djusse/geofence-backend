-- Migration V15: Add ON DELETE CASCADE to subtype parameter tables
--
-- The joined inheritance mapping (numeric_parameters, string_parameters,
-- geospatial_parameters) references object_parameters(id) without CASCADE.
-- This prevents deleting a parameter row when its subtype row still exists.
-- Adding CASCADE lets PostgreSQL delete child rows automatically when the
-- parent row in object_parameters is removed.

ALTER TABLE numeric_parameters
    DROP CONSTRAINT IF EXISTS fk_numeric_parameters_base,
    ADD CONSTRAINT fk_numeric_parameters_base
        FOREIGN KEY (id) REFERENCES object_parameters (id) ON DELETE CASCADE;

ALTER TABLE string_parameters
    DROP CONSTRAINT IF EXISTS fk_string_parameters_base,
    ADD CONSTRAINT fk_string_parameters_base
        FOREIGN KEY (id) REFERENCES object_parameters (id) ON DELETE CASCADE;

ALTER TABLE geospatial_parameters
    DROP CONSTRAINT IF EXISTS fk_geospatial_parameters_base,
    ADD CONSTRAINT fk_geospatial_parameters_base
        FOREIGN KEY (id) REFERENCES object_parameters (id) ON DELETE CASCADE;
