CREATE TYPE public.payment_status AS ENUM (
    'pending',
    'confirmed'
);

ALTER TABLE public.payments
    ADD COLUMN status public.payment_status NOT NULL DEFAULT 'pending';