ALTER TABLE public.rents
    ALTER COLUMN tenant_id DROP NOT NULL,
    ADD COLUMN invite_code_hash varchar(64) UNIQUE,
    ADD COLUMN invite_expires_at timestamptz;

ALTER TABLE public.rents
    ADD CONSTRAINT chk_rent_tenant_required
    CHECK (
        tenant_id IS NOT NULL
        OR status IN ('pending', 'terminated')
    );

ALTER TABLE public.rents
    ADD CONSTRAINT chk_rent_invitation
    CHECK (
        (
            invite_code_hash IS NULL
            AND invite_expires_at IS NULL
        )
        OR (
            invite_code_hash IS NOT NULL
            AND invite_expires_at IS NOT NULL
            AND tenant_id IS NULL
            AND status = 'pending'
        )
    );