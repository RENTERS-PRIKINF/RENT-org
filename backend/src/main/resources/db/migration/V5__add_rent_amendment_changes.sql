ALTER TABLE public.rent_amendments
    ADD COLUMN changes jsonb NOT NULL DEFAULT '{}'::jsonb;

ALTER TABLE public.rent_amendments
    ALTER COLUMN changes DROP DEFAULT;

ALTER TABLE public.rent_amendments
    ADD CONSTRAINT chk_rent_amendments_changes_object
    CHECK (jsonb_typeof(changes) = 'object');