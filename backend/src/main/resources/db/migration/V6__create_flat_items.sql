CREATE TABLE public.flat_items (
    item_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    flat_id bigint NOT NULL,
    name varchar(255) NOT NULL,
    quantity integer NOT NULL,
    condition text NOT NULL,
    photo_url varchar(500),
    description text,
    replacement_required boolean NOT NULL DEFAULT false,

    CONSTRAINT flat_items_flat_id_fkey
        FOREIGN KEY (flat_id)
        REFERENCES public.flats(flat_id)
        ON DELETE CASCADE,

    CONSTRAINT chk_flat_items_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_flat_items_name
        CHECK (btrim(name) <> ''),

    CONSTRAINT chk_flat_items_condition
        CHECK (btrim(condition) <> '')
);

CREATE INDEX idx_flat_items_flat
    ON public.flat_items(flat_id);